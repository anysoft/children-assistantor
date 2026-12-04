package com.familygrowth.preventive.service;

import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.LocalDate;
import java.util.*;

/** Pure projection of an explicitly selected, sourced schedule; never authorizes vaccination. */
@Service
public class VaccinationScheduleService {
    public enum Status { UPCOMING, DUE, COMPLETED, OVERDUE, NOT_APPLICABLE, UNKNOWN }
    public enum Reason {
        RECORDED, EXPLICITLY_NOT_APPLICABLE, BEFORE_WINDOW, WITHIN_WINDOW, AFTER_WINDOW,
        REFERENCE_NOT_VERIFIED, MISSING_AGE_WINDOW, MISSING_PREVIOUS_DOSE,
        AMBIGUOUS_PREVIOUS_DOSE, CONFLICTING_WINDOWS
    }

    /** verified must be set by the reference publication workflow, not a family request. */
    public record Standard(long id, String code, String version, String countryCode, String regionCode,
                           String sourceName, URI sourceUrl, LocalDate effectiveFrom,
                           LocalDate effectiveTo, boolean verified) {
        public Standard {
            positive(id, "standardId");
            required(code, "code"); required(version, "version"); required(countryCode, "countryCode");
            required(sourceName, "sourceName"); Objects.requireNonNull(sourceUrl, "sourceUrl");
            if (!("https".equalsIgnoreCase(sourceUrl.getScheme()) || "http".equalsIgnoreCase(sourceUrl.getScheme()))
                    || sourceUrl.getHost() == null || sourceUrl.getUserInfo() != null)
                throw new IllegalArgumentException("Source must be an absolute HTTP(S) URL without credentials");
            Objects.requireNonNull(effectiveFrom, "effectiveFrom");
            if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom))
                throw new IllegalArgumentException("Invalid reference validity interval");
        }
    }

    public record Entry(long id, long standardId, long vaccineId, int doseNumber,
                        Integer ageMinDays, Integer ageMaxDays, Integer intervalDays) {
        public Entry {
            positive(id, "entryId"); positive(standardId, "standardId"); positive(vaccineId, "vaccineId");
            positive(doseNumber, "doseNumber");
            nonnegative(ageMinDays, "ageMinDays"); nonnegative(ageMaxDays, "ageMaxDays");
            nonnegative(intervalDays, "intervalDays");
            if (ageMinDays != null && ageMaxDays != null && ageMaxDays < ageMinDays)
                throw new IllegalArgumentException("Invalid age window");
            if (intervalDays != null && doseNumber == 1)
                throw new IllegalArgumentException("Dose 1 has no previous dose anchor");
        }
    }

    /** An optional entry link pins provenance. Unlinked records can match an exact vaccine/dose pair. */
    public record Vaccination(long id, long childId, long vaccineId, Integer doseNumber,
                              Long scheduleEntryId, LocalDate vaccinatedAt) {
        public Vaccination {
            positive(id, "recordId"); positive(childId, "childId"); positive(vaccineId, "vaccineId");
            if (doseNumber != null) positive(doseNumber, "doseNumber");
            if (scheduleEntryId != null) positive(scheduleEntryId, "scheduleEntryId");
            Objects.requireNonNull(vaccinatedAt, "vaccinatedAt");
        }
    }

    public record Item(long entryId, long vaccineId, int doseNumber, Status status, Reason reason,
                       LocalDate dueFrom, LocalDate dueThrough, boolean reminderEligible,
                       List<Long> vaccinationRecordIds) {
        public Item { vaccinationRecordIds = List.copyOf(vaccinationRecordIds); }
    }

    public record Result(long childId, LocalDate asOf, Standard standard, List<Item> items) {
        public Result { items = List.copyOf(items); }
    }

    /**
     * asOf is the child's local date, supplied by ChildTimeService at the application boundary.
     * NOT_APPLICABLE requires an explicit persisted configuration, never an age/region inference.
     * No database writes, task creation, clinical dose validation or catch-up recommendations occur here.
     */
    public Result calculate(long childId, LocalDate birthday, LocalDate asOf, Standard standard,
                            List<Entry> entries, List<Vaccination> records,
                            Set<Long> explicitlyNotApplicable, boolean remindersEnabled, int remindDaysBefore) {
        positive(childId, "childId"); Objects.requireNonNull(birthday, "birthday");
        Objects.requireNonNull(asOf, "asOf"); Objects.requireNonNull(standard, "standard");
        entries = List.copyOf(entries); records = List.copyOf(records);
        explicitlyNotApplicable = Set.copyOf(explicitlyNotApplicable);
        if (birthday.isAfter(asOf) || remindDaysBefore < 0)
            throw new IllegalArgumentException("Invalid birthday or reminder lead days");
        Set<Long> entryIds = new HashSet<>();
        Set<String> doses = new HashSet<>();
        Map<Long, Entry> byId = new HashMap<>();
        for (Entry entry : entries) {
            if (entry.standardId() != standard.id() || !entryIds.add(entry.id())
                    || !doses.add(entry.vaccineId() + ":" + entry.doseNumber()))
                throw new IllegalArgumentException("Mixed standard, duplicate entry or ambiguous vaccine/dose");
            byId.put(entry.id(), entry);
        }
        if (!entryIds.containsAll(explicitlyNotApplicable))
            throw new IllegalArgumentException("Exclusion does not belong to selected standard");
        Set<Long> recordIds = new HashSet<>();
        for (Vaccination record : records) {
            if (record.childId() != childId || !recordIds.add(record.id()) || record.vaccinatedAt().isBefore(birthday))
                throw new IllegalArgumentException("Foreign child, duplicate record or pre-birth vaccination");
            Entry linked = byId.get(record.scheduleEntryId());
            if (linked != null && (linked.vaccineId() != record.vaccineId()
                    || record.doseNumber() != null && linked.doseNumber() != record.doseNumber()))
                throw new IllegalArgumentException("Record does not match linked schedule entry");
        }
        List<Vaccination> historical = records.stream().filter(r -> !r.vaccinatedAt().isAfter(asOf)).toList();
        List<Item> result = new ArrayList<>();
        for (Entry entry : entries.stream().sorted(Comparator.comparingLong(Entry::vaccineId)
                .thenComparingInt(Entry::doseNumber).thenComparingLong(Entry::id)).toList()) {
            List<Long> completed = historical.stream().filter(r -> matches(r, entry)).map(Vaccination::id).sorted().toList();
            if (!completed.isEmpty()) {
                // Completion means an actual record exists, not that its timing is medically valid.
                result.add(item(entry, Status.COMPLETED, Reason.RECORDED, null, null, false, completed));
                continue;
            }
            if (explicitlyNotApplicable.contains(entry.id())) {
                result.add(item(entry, Status.NOT_APPLICABLE, Reason.EXPLICITLY_NOT_APPLICABLE, null, null, false, List.of()));
                continue;
            }
            if (!standard.verified()) {
                result.add(unknown(entry, Reason.REFERENCE_NOT_VERIFIED)); continue;
            }
            LocalDate min = entry.ageMinDays() == null ? null : birthday.plusDays(entry.ageMinDays());
            LocalDate max = entry.ageMaxDays() == null ? null : birthday.plusDays(entry.ageMaxDays());
            if (entry.intervalDays() != null) {
                // A version-linked previous dose must belong to this version; never silently remap versions.
                Entry previous = entries.stream().filter(e -> e.vaccineId() == entry.vaccineId()
                        && e.doseNumber() == entry.doseNumber() - 1).findFirst().orElse(null);
                List<LocalDate> anchors = historical.stream()
                        .filter(r -> previous != null ? matches(r, previous)
                                : r.scheduleEntryId() == null && r.vaccineId() == entry.vaccineId()
                                && Objects.equals(r.doseNumber(), entry.doseNumber() - 1))
                        .map(Vaccination::vaccinatedAt).distinct().toList();
                if (anchors.isEmpty()) { result.add(unknown(entry, Reason.MISSING_PREVIOUS_DOSE)); continue; }
                if (anchors.size() > 1) { result.add(unknown(entry, Reason.AMBIGUOUS_PREVIOUS_DOSE)); continue; }
                LocalDate intervalMin = anchors.getFirst().plusDays(entry.intervalDays());
                min = min == null || intervalMin.isAfter(min) ? intervalMin : min;
            }
            if (min == null) { result.add(unknown(entry, Reason.MISSING_AGE_WINDOW)); continue; }
            if (max != null && min.isAfter(max)) { result.add(unknown(entry, Reason.CONFLICTING_WINDOWS)); continue; }
            Status status = asOf.isBefore(min) ? Status.UPCOMING
                    : max != null && asOf.isAfter(max) ? Status.OVERDUE : Status.DUE;
            Reason reason = status == Status.UPCOMING ? Reason.BEFORE_WINDOW
                    : status == Status.OVERDUE ? Reason.AFTER_WINDOW : Reason.WITHIN_WINDOW;
            boolean remind = remindersEnabled && !asOf.isBefore(min.minusDays(remindDaysBefore));
            result.add(item(entry, status, reason, min, max, remind, List.of()));
        }
        return new Result(childId, asOf, standard, result);
    }

    private boolean matches(Vaccination record, Entry entry) {
        return record.vaccineId() == entry.vaccineId()
                && (record.scheduleEntryId() != null ? record.scheduleEntryId() == entry.id()
                : Objects.equals(record.doseNumber(), entry.doseNumber()));
    }

    private Item unknown(Entry entry, Reason reason) {
        return item(entry, Status.UNKNOWN, reason, null, null, false, List.of());
    }

    private Item item(Entry entry, Status status, Reason reason, LocalDate min, LocalDate max,
                      boolean reminder, List<Long> records) {
        return new Item(entry.id(), entry.vaccineId(), entry.doseNumber(), status, reason, min, max, reminder, records);
    }

    private static void positive(long value, String name) {
        if (value <= 0) throw new IllegalArgumentException(name + " must be positive");
    }
    private static void nonnegative(Integer value, String name) {
        if (value != null && value < 0) throw new IllegalArgumentException(name + " cannot be negative");
    }
    private static void required(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }
}
