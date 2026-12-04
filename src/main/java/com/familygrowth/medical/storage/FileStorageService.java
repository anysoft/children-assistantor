package com.familygrowth.medical.storage;
import java.io.IOException;

/** Shared private health/medical storage; keys are never public URLs. */
public interface FileStorageService {
    String put(byte[] bytes) throws IOException;
    byte[] read(String key) throws IOException;
    void discardFailedUpload(String key) throws IOException;
}
