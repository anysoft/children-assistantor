package com.familygrowth.medical.service;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.common.exception.*;
import com.familygrowth.medical.storage.FileStorageService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;

@Service @RequiredArgsConstructor
public class HealthAttachmentService {
 public enum OwnerType {
  MEDICAL_VISIT("child_medical_visit",ChildAction.VIEW_MEDICAL,ChildAction.RECORD_MEDICAL_VISIT),
  VACCINATION("child_vaccination_record",ChildAction.VIEW_VACCINE,ChildAction.MANAGE_VACCINE),
  VISION_EXAM("child_vision_exam",ChildAction.VIEW_VISION,ChildAction.MANAGE_VISION),
  GLASSES_PRESCRIPTION("child_glasses_prescription",ChildAction.VIEW_VISION,ChildAction.MANAGE_VISION),
  DENTAL_VISIT("child_dental_visit",ChildAction.VIEW_DENTAL,ChildAction.MANAGE_DENTAL),
  TOOTH_EVENT("child_tooth_event",ChildAction.VIEW_DENTAL,ChildAction.MANAGE_DENTAL),
  PHYSICAL_EXAM("child_physical_exam",ChildAction.VIEW_PHYSICAL_EXAM,ChildAction.MANAGE_PHYSICAL_EXAM),
  DEVELOPMENT_ASSESSMENT("child_development_assessment",ChildAction.VIEW_ASSESSMENT,ChildAction.EDIT_ASSESSMENT),
  DEVELOPMENT_SCHOOL("child_school_profile",ChildAction.VIEW_SCHOOL,ChildAction.EDIT_SCHOOL),
  DEVELOPMENT_LEARNING("child_learning_observation",ChildAction.VIEW_LEARNING,ChildAction.EDIT_LEARNING);
  final String table;final ChildAction read,write;
  OwnerType(String table,ChildAction read,ChildAction write){this.table=table;this.read=read;this.write=write;}
 }
 public record Metadata(long id,long childId,String ownerType,long ownerId,String originalName,String mediaType,long byteSize) {}
 public record Download(Metadata metadata,byte[] bytes) {}
 private final JdbcTemplate db;
 private final FileStorageService storage;
 private final ChildPermissionService permissions;
 private final AuditService audit;
 public List<Metadata> list(long childId,OwnerType type,long ownerId) {
  authorize(childId,type,ownerId,false);
  return db.query("SELECT * FROM child_health_attachment WHERE child_id=? AND owner_type=? AND owner_id=? AND deleted=0 ORDER BY created_at,id",new DataClassRowMapper<>(Metadata.class),childId,type.name(),ownerId);
 }
 @Transactional
 public Metadata upload(long childId,OwnerType type,long ownerId,MultipartFile upload) throws IOException {
  authorize(childId,type,ownerId,true);
  if(db.queryForList("SELECT id FROM child WHERE id=? AND deleted=0 FOR UPDATE",Long.class,childId).isEmpty())throw new ResourceNotFoundException("儿童",childId);
  authorize(childId,type,ownerId,true);
  if(upload.isEmpty()||upload.getSize()>10*1024*1024)throw new BusinessException("附件须为 1 字节至 10 MB 的 PDF、PNG 或 JPEG 文件");
  byte[] bytes;
  try(var input=upload.getInputStream()){bytes=input.readNBytes(10*1024*1024+1);}
  if(bytes.length>10*1024*1024)throw new BusinessException("附件过大");
  String media=mediaType(bytes),key=storage.put(bytes);
  TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
   @Override public void afterCompletion(int status){if(status!=STATUS_COMMITTED)try{storage.discardFailedUpload(key);}catch(IOException ignored){/* Private orphan, never publicly addressable. */}}
  });
  String name=upload.getOriginalFilename()==null?"report":upload.getOriginalFilename().replaceAll("[\\\\/\\p{Cntrl}]","_");
  if(name.length()>200)name=name.substring(0,200);
  long id=IdWorker.getId(),actor=SecurityUtils.currentUser().id();
  db.update("INSERT INTO child_health_attachment(id,child_id,owner_type,owner_id,storage_key,original_name,media_type,byte_size,created_by,updated_by) VALUES(?,?,?,?,?,?,?,?,?,?)",id,childId,type.name(),ownerId,key,name,media,bytes.length,actor,actor);
  audit.record("UPLOAD_HEALTH_ATTACHMENT","CHILD_HEALTH_ATTACHMENT",id,childId,"type="+type.name());return required(id);
 }
 public Download download(long id) throws IOException {
  var m=required(id);authorize(m.childId(),OwnerType.valueOf(m.ownerType()),m.ownerId(),false);
  String key=db.queryForObject("SELECT storage_key FROM child_health_attachment WHERE id=? AND deleted=0",String.class,id);
  var bytes=storage.read(key);if(bytes.length!=m.byteSize())throw new IOException("Attachment size mismatch");
  audit.record("DOWNLOAD_HEALTH_ATTACHMENT","CHILD_HEALTH_ATTACHMENT",id,m.childId(),"authorized download");return new Download(m,bytes);
 }
 @Transactional
 public void delete(long id) {
  var m=required(id);authorize(m.childId(),OwnerType.valueOf(m.ownerType()),m.ownerId(),true);
  db.update("UPDATE child_health_attachment SET deleted=1,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND deleted=0",SecurityUtils.currentUser().id(),id);
  audit.record("DELETE_HEALTH_ATTACHMENT","CHILD_HEALTH_ATTACHMENT",id,m.childId(),"logical deletion; private bytes retained");
 }
 private Metadata required(long id){var rows=db.query("SELECT * FROM child_health_attachment WHERE id=? AND deleted=0",new DataClassRowMapper<>(Metadata.class),id);if(rows.isEmpty())throw new ResourceNotFoundException("附件",id);return rows.getFirst();}
 private void authorize(long childId,OwnerType type,long ownerId,boolean write) {
  permissions.require(childId,write?type.write:type.read);
  if(db.queryForObject("SELECT COUNT(*) FROM "+type.table+" WHERE id=? AND child_id=? AND deleted=0",Integer.class,ownerId,childId)!=1)throw new ForbiddenException("附件归属记录不存在或不属于该儿童");
 }
 static String mediaType(byte[] bytes) {
  if(bytes.length>=5&&bytes[0]=='%'&&bytes[1]=='P'&&bytes[2]=='D'&&bytes[3]=='F'&&bytes[4]=='-')return "application/pdf";
  if(bytes.length>=8&&java.util.Arrays.equals(java.util.Arrays.copyOf(bytes,8),new byte[]{(byte)137,80,78,71,13,10,26,10}))return "image/png";
  if(bytes.length>=3&&(bytes[0]&255)==255&&(bytes[1]&255)==216&&(bytes[2]&255)==255)return "image/jpeg";
  throw new BusinessException("仅支持具有正确文件头的 PDF、PNG、JPEG，不接受 HTML 或 SVG");
 }
}
