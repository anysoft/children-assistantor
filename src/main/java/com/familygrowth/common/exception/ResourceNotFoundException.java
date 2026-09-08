package com.familygrowth.common.exception;

public class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException(String resource, Object id) { super(40401, resource + "不存在: " + id); }
}
