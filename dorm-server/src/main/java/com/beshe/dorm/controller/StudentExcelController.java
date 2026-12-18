package com.beshe.dorm.controller;

import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.service.StudentService;
import com.beshe.dorm.util.UserContext;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.util.*;
import java.util.zip.ZipInputStream;
import static com.beshe.dorm.common.Menu.*;

@RestController
@RequestMapping("/api/students/excel")
public class StudentExcelController {
    private final StudentService students;
    private static final List<String> HEADER = List.of("学号", "姓名", "性别", "班级");

    public StudentExcelController(StudentService students) {
        this.students = students;
    }

    @GetMapping("/template")
    @RequireMenu(value = STUDENTS, roles = 5)
    public ResponseEntity<byte[]> template() throws IOException {
        return workbook(true, List.of());
    }

    @GetMapping("/export")
    @RequireMenu({STUDENTS, CLASS_STAY})
    public ResponseEntity<byte[]> export(@RequestParam(required=false) String name,
            @RequestParam(required=false) String studentNo, @RequestParam(required=false) String className,
            @RequestParam(required=false) Integer buildingId, @RequestParam(required=false) Integer roomId,
            @RequestParam(defaultValue="false") boolean onlyNoRoom,
            @RequestParam(defaultValue="") String keyword) throws IOException {
        Integer own = UserContext.dormBuildingId();
        if (own != null && buildingId != null && !own.equals(buildingId)) throw new BizException(403, "仅能导出本楼栋");
        var page = students.page(1, 10001, name, studentNo, className, own == null ? buildingId : own, roomId, onlyNoRoom);
        if (page.getTotal() > 10000) throw new BizException(400, "超过一万条，请按班级或楼栋分批导出");
        String term = keyword.strip().toLowerCase(Locale.ROOT);
        var rows = page.getList();
        if (UserContext.has(CLASS_STAY) && className != null && !className.isBlank()) {
            rows.removeIf(r -> !className.equals(r.get("className")));
        }
        if (!term.isEmpty()) rows.removeIf(r -> List.of("name","studentNo","buildingName","roomNo").stream()
                .noneMatch(k -> Objects.toString(r.get(k),"").toLowerCase(Locale.ROOT).contains(term)));
        return workbook(false, rows);
    }

    private ResponseEntity<byte[]> workbook(boolean template, List<Map<String,Object>> students) throws IOException {
        try (var book = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            var sheet = book.createSheet(template ? "学生导入" : "住宿明细");
            var titles = new ArrayList<>(HEADER);
            if (!template) titles.addAll(List.of("楼栋","宿舍","床号","床位状态","入住时间"));
            var style = book.createCellStyle();
            var font = book.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            style.setFont(font);
            style.setFillForegroundColor(IndexedColors.TEAL.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var text = book.createCellStyle();
            text.setDataFormat(book.createDataFormat().getFormat("@"));
            var header = sheet.createRow(0);
            for (int i=0; i<titles.size(); i++) {
                sheet.setColumnWidth(i, (i == 2 || i == 6 ? 10 : 24) * 256);
                sheet.setDefaultColumnStyle(i, text);
                var cell = header.createCell(i);
                cell.setCellValue(titles.get(i));
                cell.setCellStyle(style);
            }
            sheet.createFreezePane(0,1);
            for (var s : students) {
                var row = sheet.createRow(sheet.getLastRowNum()+1);
                Object[] fields = {s.get("studentNo"), s.get("name"), "1".equals(String.valueOf(s.get("gender"))) ? "男":"女",
                        s.get("className"), s.get("buildingName"), s.get("roomNo"), s.get("bedNo"),
                        s.get("roomId")==null ? "未入住" : "1".equals(String.valueOf(s.get("bedConfirmed"))) ? "已确认":"待核实",
                        s.get("checkinTime")};
                for (int i=0; i<fields.length; i++) {
                    String value = Objects.toString(fields[i], "");
                    if (i==8) value = value.replace('T',' ').replaceFirst("[.]0$", "");
                    row.createCell(i).setCellValue(value);
                }
            }
            book.write(out);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                    .header("Content-Disposition", "attachment; filename=" + (template ? "students" : "accommodation") + ".xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        }
    }

    @PostMapping("/import")
    @RequireMenu(value = STUDENTS, roles = 5)
    @Transactional
    public Result<Integer> upload(@RequestParam MultipartFile file) {
        if (file.isEmpty() || file.getSize() > 2*1024*1024) throw new BizException(400, "请选择 2 MB 以内的 xlsx 文件");
        int count = 0;
        try (var zip = new ZipInputStream(file.getInputStream())) {
            int total = 0, entries = 0;
            byte[] buffer = new byte[8192];
            while (zip.getNextEntry() != null) {
                if (++entries > 100) throw new BizException(400, "文件过于复杂，请使用模板");
                for (int n; (n = zip.read(buffer)) != -1;) {
                    total += n;
                    if (total > 8*1024*1024) throw new BizException(400, "表格内容过大，请分批导入");
                }
            }
        } catch (IOException e) { throw new BizException(400, "无法读取文件，请使用 xlsx 模板"); }
        try (var book = new XSSFWorkbook(file.getInputStream())) {
            if (book.getNumberOfSheets()!=1) throw new BizException(400, "请仅保留一个工作表");
            var sheet = book.getSheetAt(0);
            if (sheet.getLastRowNum()>500) throw new BizException(400, "每次最多导入 500 行");
            if (!HEADER.equals(values(sheet.getRow(0)))) throw new BizException(400, "表头须为学号、姓名、性别、班级");
            for (int i=1; i<=sheet.getLastRowNum(); i++) {
                var row = sheet.getRow(i);
                if (row == null) continue;
                var v = values(row);
                if (v.stream().allMatch(String::isBlank)) continue;
                String error = "第 " + (i+1) + " 行，";
                if (v.stream().anyMatch(String::isBlank)) throw new BizException(400, error+"四列均为必填");
                if (v.get(0).length()>30 || v.get(1).length()>50 || v.get(3).length()>50)
                    throw new BizException(400, error+"学号最多30字符，姓名和班级最多50字符");
                if (!List.of("男","女").contains(v.get(2))) throw new BizException(400, error+"性别请填男或女");
                try {
                    students.create(Map.of("studentNo",v.get(0),"name",v.get(1),
                            "gender",v.get(2).equals("男") ? 1:2,"className",v.get(3)));
                } catch (BizException e) { throw new BizException(400, error + e.getMessage()); }
                count++;
            }
        } catch (BizException e) { throw e; }
        catch (IOException | IllegalArgumentException | org.apache.poi.ooxml.POIXMLException e) {
            throw new BizException(400, "文件格式错误，请使用 xlsx 模板");
        }
        if (count==0) throw new BizException(400, "没有可导入的学生");
        return Result.ok(count);
    }

    private List<String> values(Row row) {
        if (row == null) return List.of();
        var values = new ArrayList<String>();
        for (int i=0; i<Math.max(4, row.getLastCellNum()); i++) {
            Cell c = row.getCell(i);
            String value = "";
            if (c != null && c.getCellType()!=CellType.BLANK) {
                if (c.getCellType()==CellType.STRING) value = c.getStringCellValue().strip();
                else if (i==0 && c.getCellType()==CellType.NUMERIC && c.getNumericCellValue()>=0
                        && c.getNumericCellValue()<1e15 && c.getNumericCellValue()==Math.floor(c.getNumericCellValue())
                        && !DateUtil.isCellDateFormatted(c)) {
                    String digits = Long.toString((long)c.getNumericCellValue());
                    String display = new DataFormatter().formatCellValue(c);
                    value = display.matches("0*" + digits) ? display : digits;
                }
                else throw new BizException(400, "第 " + (row.getRowNum()+1) + " 行，请用文本填写，不能使用公式");
            }
            if (i<4) values.add(value);
            else if (!value.isBlank()) throw new BizException(400, "第 " + (row.getRowNum()+1) + " 行包含模板以外的数据");
        }
        return values;
    }
}
