package com.familygrowth.preventive;
import com.familygrowth.medical.storage.LocalFileStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.assertj.core.api.Assertions.*;
class PrivateFileStorageTest {
 @TempDir Path root;
 @Test void rejectsTraversalAndSymlinkAndPreservesBytes() throws Exception {
  var storage=new LocalFileStorageService(root.toString());byte[] bytes={1,2,3};String key=storage.put(bytes);
  assertThat(storage.read(key)).containsExactly(bytes);
  assertThatThrownBy(()->storage.read("../secret")).isInstanceOf(java.io.IOException.class);
  String link="00000000-0000-0000-0000-000000000000";
  Files.createSymbolicLink(root.resolve(link),root.resolve(key));
  assertThatThrownBy(()->storage.read(link)).isInstanceOf(java.io.IOException.class);
  storage.discardFailedUpload(key);assertThat(Files.exists(root.resolve(key))).isFalse();
 }
}
