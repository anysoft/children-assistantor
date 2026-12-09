package com.familygrowth.planning.service;

import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class PlanningOperationService {
    private final JdbcTemplate db;
    private final ChildDailyRecordMapper locks;
    private final ChildPermissionService permissions;
    private final ObjectMapper json;

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public <T> T execute(long child,String operation,String key,Object request,boolean preview,Class<T> type,Supplier<T> action) {
        permissions.require(child, ChildAction.MANAGE_MEAL_PLAN);
        if (key==null || preview) return action.get();
        if (key.isBlank() || key.length()>160) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid Idempotency-Key");
        locks.lockChild(child);
        var actor=SecurityUtils.currentUserIdOrNull();
        String hash;
        try { hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(request))); }
        catch(NoSuchAlgorithmException e){ throw new IllegalStateException(e); }
        var rows=db.queryForList("SELECT request_hash,result_json FROM meal_plan_operation WHERE child_id=? AND user_id=? AND operation=? AND request_key=? FOR UPDATE",
                child,actor,operation,key);
        if(!rows.isEmpty()){
            var row=rows.getFirst();
            if(!hash.equals(row.get("request_hash"))) throw new ResponseStatusException(HttpStatus.CONFLICT,"Idempotency-Key 已用于其他请求");
            return json.readValue(row.get("result_json").toString(),type);
        }
        var result=action.get();
        db.update("INSERT INTO meal_plan_operation(child_id,user_id,operation,request_key,request_hash,result_json) VALUES(?,?,?,?,?,?)",
                child,actor,operation,key,hash,json.writeValueAsString(result));
        return result;
    }
}
