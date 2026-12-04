package com.familygrowth.report.service;
import org.springframework.stereotype.Component;import com.familygrowth.common.exception.BusinessException;import java.util.*;import java.util.regex.*;
@Component public class DeterministicNarrativeEnhancer implements ReportNarrativeEnhancer {
 private static final Set<String> ALLOWED=Set.of("childName","periodStart","periodEnd","heightDeltaCm","weightDeltaKg","sampleCount","coverageText");
 private static final Pattern VARIABLE=Pattern.compile("\\{\\{([a-zA-Z][a-zA-Z0-9]*)\\}\\}");
 public String render(String template,Map<String,Object> facts){if(template==null)return "";var m=VARIABLE.matcher(template);var result=new StringBuffer();while(m.find()){if(!ALLOWED.contains(m.group(1)))throw new BusinessException("报告模板变量未获允许");m.appendReplacement(result,Matcher.quoteReplacement(Objects.toString(facts.get(m.group(1)),"未记录")));}m.appendTail(result);if(result.indexOf("{{")>=0||result.indexOf("}}")>=0)throw new BusinessException("报告模板无效");return result.toString();}
}
