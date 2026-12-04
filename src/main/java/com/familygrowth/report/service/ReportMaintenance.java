package com.familygrowth.report.service;
import com.familygrowth.medical.storage.FileStorageService;
import com.familygrowth.report.config.ReportConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
@Component @RequiredArgsConstructor public class ReportMaintenance {
 private final ReportStore store;private final FileStorageService files;private final ReportConfig config;
 @Scheduled(cron="${reports.cleanup-cron:0 45 3 * * *}") public void cleanup(){if(!config.isEnabled())return;
  // Never delete active reports or annual snapshots. Only terminal jobs and artifacts of deleted reports.
  store.db.update("DELETE FROM report_generation_job WHERE job_status IN ('SUCCESS','FAILED','CANCELLED') AND created_at<UTC_TIMESTAMP()-INTERVAL 90 DAY LIMIT 1000");
  for(var artifact:store.rows("SELECT a.id,a.storage_key FROM report_artifact a JOIN child_report r ON r.id=a.report_id WHERE r.deleted=TRUE AND r.updated_at<UTC_TIMESTAMP()-INTERVAL 30 DAY ORDER BY a.id LIMIT 100"))try{files.discardFailedUpload(artifact.get("storageKey").toString());store.db.update("DELETE FROM report_artifact WHERE id=?",artifact.get("id"));}catch(java.io.IOException ignored){/* Retain metadata for a later retry; never log private storage keys. */}
 }
}
