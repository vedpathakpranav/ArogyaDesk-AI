package com.arogyadesk.config;

import com.arogyadesk.entity.Patient;
import com.arogyadesk.entity.User;
import com.arogyadesk.entity.enums.Role;
import com.arogyadesk.repository.PatientRepository;
import com.arogyadesk.repository.UserRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Component
public class StartupDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupDataSeeder.class);

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.documents.dir:../documents}")
    private String documentsDir;

    public StartupDataSeeder(
            UserRepository userRepository,
            PatientRepository patientRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedStaffAccounts();
        List<PatientCredentialRow> rows = seedDemoPatients();
        generateExcelCredentialsFile(rows);
    }

    private void seedStaffAccounts() {
        if (!userRepository.existsByUsername("dr_alisha")) {
            User doctor = new User();
            doctor.setUsername("dr_alisha");
            doctor.setPassword(passwordEncoder.encode("AlishaDoc@2026!"));
            doctor.setFullName("Dr. Alisha");
            doctor.setEmail("dr.alisha@alishaclinic.local");
            doctor.setPhone("+91-9820011001");
            doctor.setRole(Role.DOCTOR);
            doctor.setActive(true);
            userRepository.save(doctor);
            log.info("Seeded Doctor account: dr_alisha");
        }

        if (!userRepository.existsByUsername("receptionist")) {
            User rec = new User();
            rec.setUsername("receptionist");
            rec.setPassword(passwordEncoder.encode("ClinicRec@2026!"));
            rec.setFullName("Priya Kulkarni");
            rec.setEmail("reception@alishaclinic.local");
            rec.setPhone("+91-9820011002");
            rec.setRole(Role.RECEPTIONIST);
            rec.setActive(true);
            userRepository.save(rec);
            log.info("Seeded Receptionist account: receptionist");
        }
    }

    private List<PatientCredentialRow> seedDemoPatients() {
        String[][] demoPeople = {
                {"Aarav Deshmukh", "34", "Male", "B+", "Pune, Maharashtra"},
                {"Sneha Joshi", "29", "Female", "O+", "Pune, Maharashtra"},
                {"Rohan Patil", "42", "Male", "A+", "Nashik, Maharashtra"},
                {"Meera Kulkarni", "37", "Female", "AB+", "Mumbai, Maharashtra"},
                {"Vikram Shinde", "51", "Male", "O-", "Thane, Maharashtra"},
                {"Ananya Gokhale", "26", "Female", "A+", "Pune, Maharashtra"},
                {"Siddharth Nair", "45", "Male", "B-", "Nagpur, Maharashtra"},
                {"Pooja Sawant", "31", "Female", "O+", "Kolhapur, Maharashtra"},
                {"Karan Malhotra", "39", "Male", "AB-", "Mumbai, Maharashtra"},
                {"Divya Bhosale", "28", "Female", "B+", "Satara, Maharashtra"},
                {"Nikhil Chavan", "48", "Male", "A-", "Pune, Maharashtra"},
                {"Rutuja Pawar", "24", "Female", "O+", "Solapur, Maharashtra"},
                {"Omkar More", "36", "Male", "B+", "Aurangabad, Maharashtra"},
                {"Kavita Verma", "55", "Female", "A+", "Mumbai, Maharashtra"},
                {"Prasad Kale", "44", "Male", "O+", "Pune, Maharashtra"},
                {"Neha Agarwal", "33", "Female", "AB+", "Thane, Maharashtra"},
                {"Aditya Menon", "40", "Male", "A+", "Navi Mumbai, Maharashtra"},
                {"Shruti Hegde", "27", "Female", "B+", "Pune, Maharashtra"},
                {"Harish Shetty", "58", "Male", "O+", "Mumbai, Maharashtra"},
                {"Tanvi Rao", "30", "Female", "A-", "Pune, Maharashtra"},
                {"Manish Tiwari", "47", "Male", "B+", "Nagpur, Maharashtra"},
                {"Pallavi Deshpande", "35", "Female", "O-", "Pune, Maharashtra"},
                {"Rajesh Gupta", "61", "Male", "A+", "Thane, Maharashtra"},
                {"Sonal Mehta", "38", "Female", "B+", "Mumbai, Maharashtra"},
                {"Yashwant Jadhav", "53", "Male", "O+", "Nashik, Maharashtra"},
                {"Aishwarya Kamble", "25", "Female", "AB+", "Pune, Maharashtra"},
                {"Deepak Iyer", "49", "Male", "A+", "Mumbai, Maharashtra"},
                {"Komal Choudhary", "32", "Female", "O+", "Pune, Maharashtra"},
                {"Saurabh Kulkarni", "41", "Male", "B-", "Thane, Maharashtra"},
                {"Vaishali Bansode", "46", "Female", "A+", "Kolhapur, Maharashtra"}
        };

        String[] passwordSuffixes = {
                "Xk9#2", "Lm4@7", "Qp8$3", "Zr5!6", "Wn2#9",
                "Vt7@4", "Hy3$8", "Bc6!5", "Df9#1", "Gj4@6",
                "Kn7$2", "Mp3!8", "Rt5#4", "Sw8@9", "Tz2$6",
                "Vb6!3", "Yc9#7", "Fd4@1", "Hg8$5", "Jk2!9",
                "Mn5#3", "Pr7@8", "St4$1", "Uv9!6", "Wx3#4",
                "Yz6@2", "Ab8$7", "Cd2!5", "Ef5#9", "Gh7@3"
        };

        List<PatientCredentialRow> rows = new ArrayList<>();

        for (int i = 0; i < 30; i++) {
            int num = i + 1;
            String padded = String.format("%02d", num);
            String username = "patient" + padded;
            String patientCode = String.format("PAT-%04d", 1000 + num);
            String tempPassword = "ArogyaP" + padded + "_" + passwordSuffixes[i];
            String fullName = demoPeople[i][0];
            int age = Integer.parseInt(demoPeople[i][1]);
            String gender = demoPeople[i][2];
            String bloodGroup = demoPeople[i][3];
            String address = demoPeople[i][4];
            String phone = String.format("+91-98100%05d", 1000 + num);
            String email = username + "@demo.arogyadesk.local";

            User user = userRepository.findByUsername(username).orElse(null);
            if (user == null) {
                user = new User();
                user.setUsername(username);
                user.setPassword(passwordEncoder.encode(tempPassword));
                user.setFullName(fullName);
                user.setEmail(email);
                user.setPhone(phone);
                user.setRole(Role.PATIENT);
                user.setActive(true);
                user = userRepository.save(user);
            }

            if (!patientRepository.existsByPatientCode(patientCode) && patientRepository.findByUserId(user.getId()).isEmpty()) {
                Patient patient = new Patient();
                patient.setUser(user);
                patient.setPatientCode(patientCode);
                patient.setFullName(fullName);
                patient.setAge(age);
                patient.setGender(gender);
                patient.setBloodGroup(bloodGroup);
                patient.setPhone(phone);
                patient.setEmail(email);
                patient.setAddress(address);
                patient.setEmergencyContact("Family Contact (+91-98220" + String.format("%05d", num) + ")");
                patient.setMedicalHistory("Demo clinical profile for ArogyDesk AI");
                patient.setAllergies("None reported");
                patientRepository.save(patient);
            }

            rows.add(new PatientCredentialRow(num, fullName, patientCode, username, tempPassword, Role.PATIENT.name()));
        }
        return rows;
    }

    private Path resolveDocumentsPath() {
        Path direct = Paths.get("documents").toAbsolutePath().normalize();
        if (Files.isDirectory(direct)) {
            return direct;
        }
        Path configured = Paths.get(documentsDir).toAbsolutePath().normalize();
        return configured;
    }

    private void generateExcelCredentialsFile(List<PatientCredentialRow> rows) {
        try {
            Path docsPath = resolveDocumentsPath();
            Files.createDirectories(docsPath);
            Path excelPath = docsPath.resolve("ArogyDesk_Patient_Login_Credentials.xlsx");

            try (Workbook workbook = new XSSFWorkbook()) {
                // Sheet 1: 30 Patient Login Credentials
                Sheet sheet = workbook.createSheet("Patient Credentials");

                CellStyle headerStyle = workbook.createCellStyle();
                headerStyle.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 0x77, (byte) 0x4D, (byte) 0x78}, null));
                headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                Font headerFont = workbook.createFont();
                headerFont.setBold(true);
                headerFont.setColor(IndexedColors.WHITE.getIndex());
                headerStyle.setFont(headerFont);
                headerStyle.setAlignment(HorizontalAlignment.CENTER);

                CellStyle dataStyle = workbook.createCellStyle();
                dataStyle.setBorderBottom(BorderStyle.THIN);
                dataStyle.setBorderTop(BorderStyle.THIN);
                dataStyle.setBorderLeft(BorderStyle.THIN);
                dataStyle.setBorderRight(BorderStyle.THIN);

                String[] columns = {"Sr. No.", "Patient Name", "Patient ID", "Username", "Temporary Password", "Role"};
                Row headerRow = sheet.createRow(0);
                for (int c = 0; c < columns.length; c++) {
                    Cell cell = headerRow.createCell(c);
                    cell.setCellValue(columns[c]);
                    cell.setCellStyle(headerStyle);
                }

                for (int i = 0; i < rows.size(); i++) {
                    PatientCredentialRow r = rows.get(i);
                    Row row = sheet.createRow(i + 1);
                    row.createCell(0).setCellValue(r.srNo);
                    row.createCell(1).setCellValue(r.patientName);
                    row.createCell(2).setCellValue(r.patientId);
                    row.createCell(3).setCellValue(r.username);
                    row.createCell(4).setCellValue(r.tempPassword);
                    row.createCell(5).setCellValue(r.role);
                    for (int c = 0; c < columns.length; c++) {
                        row.getCell(c).setCellStyle(dataStyle);
                    }
                }

                for (int c = 0; c < columns.length; c++) {
                    sheet.autoSizeColumn(c);
                }

                // Sheet 2: Staff Demo Login Credentials
                Sheet staffSheet = workbook.createSheet("Staff Demo Credentials");
                Row sHeader = staffSheet.createRow(0);
                String[] sCols = {"Name", "Username", "Password", "Role"};
                for (int c = 0; c < sCols.length; c++) {
                    Cell cell = sHeader.createCell(c);
                    cell.setCellValue(sCols[c]);
                    cell.setCellStyle(headerStyle);
                }
                Row docRow = staffSheet.createRow(1);
                docRow.createCell(0).setCellValue("Dr. Alisha");
                docRow.createCell(1).setCellValue("dr_alisha");
                docRow.createCell(2).setCellValue("AlishaDoc@2026!");
                docRow.createCell(3).setCellValue("DOCTOR");

                Row recRow = staffSheet.createRow(2);
                recRow.createCell(0).setCellValue("Priya Kulkarni");
                recRow.createCell(1).setCellValue("receptionist");
                recRow.createCell(2).setCellValue("ClinicRec@2026!");
                recRow.createCell(3).setCellValue("RECEPTIONIST");

                for (int c = 0; c < sCols.length; c++) {
                    staffSheet.autoSizeColumn(c);
                }

                try (FileOutputStream fos = new FileOutputStream(excelPath.toFile())) {
                    workbook.write(fos);
                }
                log.info("Generated patient credentials Excel file at: {}", excelPath);
            }
        } catch (Exception e) {
            log.warn("Could not write Excel credentials file: {}", e.getMessage());
        }
    }

    private record PatientCredentialRow(
            int srNo,
            String patientName,
            String patientId,
            String username,
            String tempPassword,
            String role) {}
}
