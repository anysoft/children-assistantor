package com.familygrowth.medical.controller;
import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.medical.service.HealthAttachmentService;
import com.familygrowth.medical.service.HealthAttachmentService.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
@RestController @RequiredArgsConstructor
public class HealthAttachmentController {
 private final HealthAttachmentService service;
 @GetMapping("/api/v1/children/{childId}/health-attachments")
 public ApiResponse<List<Metadata>> list(@PathVariable long childId,@RequestParam OwnerType ownerType,@RequestParam long ownerId){return ApiResponse.success(service.list(childId,ownerType,ownerId));}
 @PostMapping(value="/api/v1/children/{childId}/health-attachments",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 public ApiResponse<Metadata> upload(@PathVariable long childId,@RequestParam OwnerType ownerType,@RequestParam long ownerId,@RequestPart("file") MultipartFile file)throws IOException{return ApiResponse.success(service.upload(childId,ownerType,ownerId,file));}
 @GetMapping("/api/v1/health-attachments/{id}/download")
 public ResponseEntity<byte[]> download(@PathVariable long id)throws IOException {
  var result=service.download(id);
  return ResponseEntity.ok().contentType(MediaType.parseMediaType(result.metadata().mediaType()))
   .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(result.metadata().originalName(),StandardCharsets.UTF_8).build().toString())
   .header("X-Content-Type-Options","nosniff").header("Content-Security-Policy","default-src 'none'; sandbox")
   .cacheControl(CacheControl.noStore()).body(result.bytes());
 }
 @DeleteMapping("/api/v1/health-attachments/{id}")
 public ApiResponse<Void> delete(@PathVariable long id){service.delete(id);return ApiResponse.success();}
}
