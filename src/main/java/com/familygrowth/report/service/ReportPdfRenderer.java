package com.familygrowth.report.service;
import com.familygrowth.report.config.ReportConfig;import org.springframework.stereotype.Component;import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.*;import org.apache.pdfbox.pdmodel.common.PDRectangle;import org.apache.pdfbox.pdmodel.font.PDType0Font;
import java.io.*;import java.nio.file.*;import java.util.*;
@Component @RequiredArgsConstructor public class ReportPdfRenderer {
 private final ReportConfig config;
 @SuppressWarnings("unchecked") public byte[] render(Map<String,Object> report) throws IOException {
 try(var doc=new PDDocument();var fontInput=config.getFontPath().isBlank()?getClass().getResourceAsStream("/fonts/NotoSansSC-Regular.ttf"):Files.newInputStream(Path.of(config.getFontPath()))){
 if(fontInput==null)throw new IOException("Chinese font missing");var font=PDType0Font.load(doc,fontInput,true);var writer=new Writer(doc,font,report);
 writer.paragraph(Objects.toString(report.get("childName"),"儿童")+" · 成长报告",22);writer.paragraph(report.get("title").toString(),13);writer.paragraph("周期："+report.get("periodStart")+" 至 "+report.get("periodEnd")+"  ·  时区："+report.get("timezone"),10);
 writer.paragraph("本报告汇总已有记录，不作医学诊断。未记录不等于零。",10);
 for(var section:(List<Map<String,Object>>)report.get("sections")){writer.paragraph(section.get("title").toString(),15);writer.paragraph(Objects.toString(section.get("summaryText"),""),10);var content=(Map<String,Object>)section.get("content");var lines=content.get("displayLines") instanceof List<?> l?l:ReportPresentation.lines(content.get("data"));for(Object line:lines)writer.paragraph(line.toString(),10);var warnings=(List<?>)content.get("warnings");if(warnings!=null&&!warnings.isEmpty())writer.paragraph("说明：部分业务依赖未齐备，请查看结构化来源详情。",10);}
 writer.close();int count=doc.getNumberOfPages();for(int i=0;i<count;i++)try(var canvas=new PDPageContentStream(doc,doc.getPage(i),PDPageContentStream.AppendMode.APPEND,true)){canvas.beginText();canvas.setFont(font,8);canvas.newLineAtOffset(40,25);canvas.showText("生成："+safe(Objects.toString(report.get("generatedAt"),""),font)+"  |  "+(i+1)+" / "+count);canvas.endText();}
 var bytes=new ByteArrayOutputStream();doc.save(bytes);return bytes.toByteArray();}
 }
 private static String safe(String value,PDType0Font font) throws IOException {StringBuilder out=new StringBuilder();for(int cp:value.codePoints().toArray()){if(Character.isISOControl(cp)){out.append(' ');continue;}String s=new String(Character.toChars(cp));try{font.encode(s);out.append(s);}catch(IllegalArgumentException e){out.append('?');}}return out.toString();}
 private static class Writer implements AutoCloseable {
 final PDDocument doc;final PDType0Font font;final Map<String,Object> report;PDPageContentStream canvas;float y;
 Writer(PDDocument doc,PDType0Font font,Map<String,Object> report)throws IOException{this.doc=doc;this.font=font;this.report=report;page();}
 void page()throws IOException{if(canvas!=null)canvas.close();if(doc.getNumberOfPages()>=500)throw new IOException("Report exceeds safe PDF page limit");var page=new PDPage(PDRectangle.A4);doc.addPage(page);canvas=new PDPageContentStream(doc,page);y=785;draw(Objects.toString(report.get("childName"),"儿童")+"  |  "+report.get("reportType")+"  |  "+report.get("periodStart")+" - "+report.get("periodEnd"),8);y-=12;}
 void draw(String value,float size)throws IOException{canvas.beginText();canvas.setFont(font,size);canvas.newLineAtOffset(40,y);canvas.showText(safe(value,font));canvas.endText();y-=size*1.65f;}
 void paragraph(String value,float size)throws IOException{
  String clean=safe(value,font);List<String> lines=new ArrayList<>();StringBuilder line=new StringBuilder();
  for(int cp:clean.codePoints().toArray()){String s=new String(Character.toChars(cp));if(font.getStringWidth(line+s)/1000*size>510&&!line.isEmpty()){lines.add(line.toString());line.setLength(0);}line.append(s);}
  if(!line.isEmpty())lines.add(line.toString());
  // Avoid punctuation-only final lines and keep short fact paragraphs on one page.
  if(lines.size()>1&&lines.getLast().codePointCount(0,lines.getLast().length())<4){String previous=lines.get(lines.size()-2);int split=previous.offsetByCodePoints(previous.length(),-3);lines.set(lines.size()-2,previous.substring(0,split));lines.set(lines.size()-1,previous.substring(split)+lines.getLast());}
  if(lines.size()<=4&&y-lines.size()*size*1.65f<65)page();
  for(String text:lines){if(y<65)page();draw(text,size);}y-=7;
 }
 public void close()throws IOException{if(canvas!=null)canvas.close();}
 }
}
