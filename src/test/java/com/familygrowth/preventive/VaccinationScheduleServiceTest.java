package com.familygrowth.preventive;

import com.familygrowth.preventive.service.VaccinationScheduleService;
import com.familygrowth.preventive.service.VaccinationScheduleService.*;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

/** Synthetic dates and identifiers: these fixtures are NOT medical schedules. */
class VaccinationScheduleServiceTest {
    private final VaccinationScheduleService service = new VaccinationScheduleService();
    private final LocalDate birth = LocalDate.of(2024, 2, 29);
    private Standard standard(long id, boolean verified) {
        return new Standard(id, "TEST_ONLY", "v" + id, "TEST", "TEST_REGION",
                "Synthetic test fixture, not clinical guidance", URI.create("https://example.invalid/reference"),
                birth, null, verified);
    }
    private Entry entry(int dose, Integer min, Integer max, Integer interval) {
        return new Entry(dose, 1, 100, dose, min, max, interval);
    }
    private Item calculate(int age, Entry entry, List<Vaccination> records) {
        return service.calculate(10, birth, birth.plusDays(age), standard(1, true), List.of(entry),
                records, Set.of(), true, 7).items().getFirst();
    }
    private Vaccination record(long id, Integer dose, Long entryId, int age) {
        return new Vaccination(id, 10, 100, dose, entryId, birth.plusDays(age));
    }

    @Test void birthdayUsesCalendarDaysIncludingLeapDayAndInclusiveWindow() {
        var e = entry(1, 10, 20, null);
        assertThat(calculate(9, e, List.of()).status()).isEqualTo(Status.UPCOMING);
        assertThat(calculate(10, e, List.of()).status()).isEqualTo(Status.DUE);
        assertThat(calculate(20, e, List.of()).status()).isEqualTo(Status.DUE);
        assertThat(calculate(21, e, List.of()).status()).isEqualTo(Status.OVERDUE);
        assertThat(calculate(10, e, List.of()).dueFrom()).isEqualTo(LocalDate.of(2024, 3, 10));
    }

    @Test void dueDoesNotMeanAdministeredAndUnlinkedExactDoseCompletesOnlyThatDose() {
        var result = service.calculate(10, birth, birth.plusDays(10), standard(1, true),
                List.of(entry(1, 10, 20, null), entry(2, 30, 40, null)),
                List.of(record(1, 1, null, 9)), Set.of(), true, 7);
        assertThat(result.items().get(0).status()).isEqualTo(Status.COMPLETED);
        assertThat(result.items().get(0).vaccinationRecordIds()).containsExactly(1L);
        assertThat(result.items().get(1).status()).isEqualTo(Status.UPCOMING);
        assertThat(calculate(10, entry(1, 10, 20, null), List.of()).vaccinationRecordIds()).isEmpty();
    }

    @Test void futureRecordsAndUnknownDoseCannotCompleteToday() {
        var e = entry(1, 10, 20, null);
        assertThat(calculate(10, e, List.of(record(1, 1, null, 11))).status()).isEqualTo(Status.DUE);
        assertThat(calculate(10, e, List.of(record(1, null, null, 9))).status()).isEqualTo(Status.DUE);
        assertThat(calculate(10, e, List.of(record(1, null, 1L, 9))).status()).isEqualTo(Status.COMPLETED);
    }

    @Test void versionsRemainIndependentAndPinnedRecordsAreNotSilentlyRemapped() {
        var oldEntry = entry(1, 10, 20, null);
        var newEntry = new Entry(20, 2, 100, 1, 30, 40, null);
        var records = List.of(record(1, 1, 1L, 9));
        assertThat(calculate(10, oldEntry, records).status()).isEqualTo(Status.COMPLETED);
        var newer = service.calculate(10, birth, birth.plusDays(10), standard(2, true), List.of(newEntry),
                records, Set.of(), true, 7);
        assertThat(newer.standard().version()).isEqualTo("v2");
        assertThat(newer.items().getFirst().status()).isEqualTo(Status.UPCOMING);
        assertThat(newer.standard().regionCode()).isEqualTo("TEST_REGION");
    }

    @Test void intervalNeedsActualPreviousDoseAndCombinesWithAgeWindow() {
        var e = entry(2, 10, 40, 15);
        assertThat(calculate(20, e, List.of()).reason()).isEqualTo(Reason.MISSING_PREVIOUS_DOSE);
        var actual = List.of(record(1, 1, null, 10));
        assertThat(calculate(20, e, actual).dueFrom()).isEqualTo(birth.plusDays(25));
        assertThat(calculate(20, e, actual).status()).isEqualTo(Status.UPCOMING);
        assertThat(calculate(25, e, actual).status()).isEqualTo(Status.DUE);
    }

    @Test void conflictingAgeIntervalAndAmbiguousPreviousDosesDoNotInventCatchup() {
        assertThat(calculate(30, entry(2, 10, 20, 15), List.of(record(1, 1, null, 15))).reason())
                .isEqualTo(Reason.CONFLICTING_WINDOWS);
        assertThat(calculate(30, entry(2, 10, 40, 15),
                List.of(record(1, 1, null, 10), record(2, 1, null, 11))).reason())
                .isEqualTo(Reason.AMBIGUOUS_PREVIOUS_DOSE);
    }

    @Test void missingWindowAndUnverifiedReferenceAreUnknownAndNeverRemind() {
        assertThat(calculate(10, entry(1, null, 20, null), List.of()).reason()).isEqualTo(Reason.MISSING_AGE_WINDOW);
        var result = service.calculate(10, birth, birth.plusDays(10), standard(1, false),
                List.of(entry(1, 10, 20, null)), List.of(), Set.of(), true, 7).items().getFirst();
        assertThat(result.status()).isEqualTo(Status.UNKNOWN);
        assertThat(result.reason()).isEqualTo(Reason.REFERENCE_NOT_VERIFIED);
        assertThat(result.reminderEligible()).isFalse();
    }

    @Test void noUpperBoundCannotManufactureAnOverdueDeadline() {
        assertThat(calculate(1000, entry(1, 10, null, null), List.of()).status()).isEqualTo(Status.DUE);
    }

    @Test void notApplicableRequiresExplicitConfigurationAndNeverHidesActualRecords() {
        var e = entry(1, 10, 20, null);
        var excluded = service.calculate(10, birth, birth.plusDays(10), standard(1, true), List.of(e),
                List.of(), Set.of(1L), true, 7).items().getFirst();
        assertThat(excluded.status()).isEqualTo(Status.NOT_APPLICABLE);
        assertThat(excluded.reminderEligible()).isFalse();
        var actual = service.calculate(10, birth, birth.plusDays(10), standard(1, true), List.of(e),
                List.of(record(1, 1, null, 9)), Set.of(1L), true, 7).items().getFirst();
        assertThat(actual.status()).isEqualTo(Status.COMPLETED);
    }

    @Test void reminderLeadBoundaryAndDisabledSetting() {
        var e = entry(1, 10, 20, null);
        assertThat(calculate(2, e, List.of()).reminderEligible()).isFalse();
        assertThat(calculate(3, e, List.of()).reminderEligible()).isTrue();
        assertThat(calculate(21, e, List.of()).reminderEligible()).isTrue();
        assertThat(calculate(10, e, List.of(record(1, 1, null, 9))).reminderEligible()).isFalse();
        assertThat(service.calculate(10, birth, birth.plusDays(10), standard(1, true), List.of(e),
                List.of(), Set.of(), false, 7).items().getFirst().reminderEligible()).isFalse();
    }

    @Test void rejectsCrossChildMixedVersionsDuplicateEntriesAndMismatchedRecordLinks() {
        var e = entry(1, 10, 20, null);
        assertThatIllegalArgumentException().isThrownBy(() -> calculate(10, e,
                List.of(new Vaccination(1, 999, 100, 1, null, birth))));
        assertThatIllegalArgumentException().isThrownBy(() -> service.calculate(10, birth, birth,
                standard(2, true), List.of(e), List.of(), Set.of(), true, 7));
        assertThatIllegalArgumentException().isThrownBy(() -> service.calculate(10, birth, birth,
                standard(1, true), List.of(e, e), List.of(), Set.of(), true, 7));
        assertThatIllegalArgumentException().isThrownBy(() -> calculate(10, e, List.of(record(1, 2, 1L, 9))));
        assertThatIllegalArgumentException().isThrownBy(() -> calculate(10, e, List.of(record(1, 1, null, -1))));
        assertThatIllegalArgumentException().isThrownBy(() -> service.calculate(10, birth, birth,
                standard(1, true), List.of(e), List.of(), Set.of(999L), true, 7));
    }

    @Test void validatesReferenceAndWindowMetadata() {
        assertThatIllegalArgumentException().isThrownBy(() -> entry(1, 20, 10, null));
        assertThatIllegalArgumentException().isThrownBy(() -> entry(1, -1, 10, null));
        assertThatIllegalArgumentException().isThrownBy(() -> entry(1, 0, 10, 1));
        assertThatIllegalArgumentException().isThrownBy(() -> new Standard(1, "test", " ", "TEST", null,
                "source", URI.create("https://example.invalid"), birth, null, true));
        assertThatIllegalArgumentException().isThrownBy(() -> new Standard(1, "test", "v1", "TEST", null,
                "source", URI.create("file:///tmp/fake"), birth, null, true));
    }

    @Test void resultIsDeterministicAndImmutable() {
        var first = entry(1, 10, 20, null); var second = entry(2, 30, 40, null);
        var a = service.calculate(10, birth, birth, standard(1, true), List.of(second, first), List.of(), Set.of(), true, 7);
        var b = service.calculate(10, birth, birth, standard(1, true), List.of(first, second), List.of(), Set.of(), true, 7);
        assertThat(a).isEqualTo(b);
        assertThatExceptionOfType(UnsupportedOperationException.class).isThrownBy(() -> a.items().clear());
    }
}
