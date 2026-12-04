package com.familygrowth.report.controller;
import com.familygrowth.report.service.ReportExportService;import lombok.RequiredArgsConstructor;import org.springframework.web.bind.annotation.*;import org.springframework.http.*;
@RestController @RequiredArgsConstructor public class ReportExportController {
 private final ReportExportService service;
 @GetMapping("/api/v1/reports/{id}/{format:pdf|json|html}") public ResponseEntity<byte[]> download(@PathVariable long id,@PathVariable String format){String type=format.toUpperCase(java.util.Locale.ROOT);return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE,ReportExportService.mime(type)).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=report-"+id+"."+format).header(HttpHeaders.CACHE_CONTROL,"no-store").header("X-Content-Type-Options","nosniff").header("Content-Security-Policy","default-src 'none'; style-src 'unsafe-inline'; sandbox").body(service.export(id,type));}
}
