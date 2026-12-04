package com.familygrowth.report;
import com.familygrowth.report.service.*;import com.familygrowth.report.config.ReportConfig;
import org.junit.jupiter.api.Test;import org.apache.pdfbox.Loader;import org.apache.pdfbox.text.PDFTextStripper;import org.apache.pdfbox.rendering.PDFRenderer;
import java.util.*;import java.nio.file.*;import javax.imageio.ImageIO;
import static org.assertj.core.api.Assertions.*;
class ReportPdfRendererTest {
 @Test void chineseLongReportWrapsAndKeepsLastLine() throws Exception {
  List<String> lines=new ArrayList<>();for(int i=1;i<=100;i++)lines.add("记录 "+i+"：这是家长记录的事实，不是医学诊断。中文长段落应正确换行，不能截断，也不能把没有记录的日期视为零。");lines.add("最后一条记录完整保留");
  var report=new LinkedHashMap<String,Object>();report.put("title","年度成长报告 - 中文测试");report.put("reportType","ANNUAL");report.put("periodStart","2025-01-01");report.put("periodEnd","2025-12-31");report.put("timezone","Asia/Shanghai");report.put("generatedAt","2026-01-01T00:00:00Z");report.put("sections",List.of(Map.of("title","健康记录","summaryText","只汇总既有事实","content",Map.of("displayLines",lines,"warnings",List.of()))));
  byte[] bytes=new ReportPdfRenderer(new ReportConfig()).render(report);Files.write(Path.of("target/report-chinese-qa.pdf"),bytes);
  try(var pdf=Loader.loadPDF(bytes)){assertThat(pdf.getNumberOfPages()).isGreaterThan(2);String text=new PDFTextStripper().getText(pdf);assertThat(text).contains("年度成长报告","最后一条记录完整保留");var renderer=new PDFRenderer(pdf);ImageIO.write(renderer.renderImageWithDPI(0,100),"png",Path.of("target/report-chinese-first.png").toFile());ImageIO.write(renderer.renderImageWithDPI(pdf.getNumberOfPages()-1,100),"png",Path.of("target/report-chinese-last.png").toFile());}
 }
 @Test void htmlEscapesMarkup(){assertThat(ReportExportService.escape("<script>alert('x')</script>")).doesNotContain("<script>").contains("&lt;script&gt;","&#39;");}
 @Test void formatterRejectsExecutableVariables(){var formatter=new DeterministicNarrativeEnhancer();assertThatThrownBy(()->formatter.render("{{Runtime}}",Map.of())).isInstanceOf(com.familygrowth.common.exception.BusinessException.class);assertThat(formatter.render("{{sampleCount}}",Map.of("sampleCount",3))).isEqualTo("3");}
}
