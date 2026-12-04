package com.familygrowth.medical.storage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

@Service
public class LocalFileStorageService implements FileStorageService {
 private final Path root;
 public LocalFileStorageService(@Value("${children-assistantor.medical.storage-root:${MEDICAL_STORAGE_ROOT:./data/private-health}}") String root) {
  this.root=Path.of(root).toAbsolutePath().normalize();
 }
 private Path file(String key) throws IOException {
  if(key==null||!key.matches("[a-f0-9-]{36}"))throw new IOException("Invalid storage key");
  if(Files.isSymbolicLink(root))throw new IOException("Symbolic storage root is not allowed");
  try{Files.createDirectories(root,java.nio.file.attribute.PosixFilePermissions.asFileAttribute(java.nio.file.attribute.PosixFilePermissions.fromString("rwx------")));}
  catch(UnsupportedOperationException ignored){Files.createDirectories(root);}
  Path file=root.resolve(key);
  if(Files.isSymbolicLink(file))throw new IOException("Symbolic links are not allowed");
  return file;
 }
 @Override public String put(byte[] bytes) throws IOException {
  String key=UUID.randomUUID().toString();Path path=file(key);
  // Set permissions at creation, not after confidential bytes have already been written.
  try(var out=openPrivate(path)) {var buffer=java.nio.ByteBuffer.wrap(bytes);while(buffer.hasRemaining())out.write(buffer);}
  catch(IOException failure){Files.deleteIfExists(path);throw failure;}
  return key;
 }
 private java.nio.channels.SeekableByteChannel openPrivate(Path path) throws IOException {
  var options=java.util.Set.<OpenOption>of(StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
  try{return Files.newByteChannel(path,options,java.nio.file.attribute.PosixFilePermissions.asFileAttribute(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")));}
  catch(UnsupportedOperationException ignored){return Files.newByteChannel(path,options);}
 }
 @Override public byte[] read(String key) throws IOException {
  Path path=file(key);if(Files.size(path)>10*1024*1024)throw new IOException("Stored file exceeds size limit");
  try(var input=Files.newInputStream(path,LinkOption.NOFOLLOW_LINKS)){return input.readNBytes(10*1024*1024+1);}
 }
 @Override public void discardFailedUpload(String key) throws IOException {Files.deleteIfExists(file(key));}
}
