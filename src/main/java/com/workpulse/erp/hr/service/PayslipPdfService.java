package com.workpulse.erp.hr.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.workpulse.erp.common.exception.ResourceNotFoundException;
import com.workpulse.erp.hr.entity.Employee;
import com.workpulse.erp.hr.entity.PayrollRun;
import com.workpulse.erp.hr.entity.Payslip;
import com.workpulse.erp.hr.repository.PayslipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

/**
 * Generates a clean, printable PDF payslip for a given Payslip ID using OpenPDF.
 */
@Service
public class PayslipPdfService {

    private final PayslipRepository payslipRepository;

    /**
     * Constructs the PDF service with access to persisted payslip records.
     *
     * @param payslipRepository repository used to load payslip, employee, and run details
     */
    public PayslipPdfService(PayslipRepository payslipRepository) {
        this.payslipRepository = payslipRepository;
    }

    /**
     * Renders a single-page A4 PDF payslip for the given payslip ID.
     *
     * @param payslipId primary key of the payslip to render
     * @return raw PDF bytes ready to stream as an HTTP download
     * @throws ResourceNotFoundException if no payslip exists with the given ID
     */
    @Transactional(readOnly = true)
    public byte[] generatePayslipPdf(Long payslipId) {
        // Load the payslip along with its associated employee and payroll run.
        Payslip payslip = payslipRepository.findById(payslipId)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip not found with id: " + payslipId));

        Employee employee = payslip.getEmployee();
        PayrollRun run = payslip.getPayrollRun();

        // Set up an A4 OpenPDF document with 40pt margins, writing into an in-memory byte buffer.
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 40, 40, 40, 40);
        PdfWriter.getInstance(document, out);
        document.open();

        // Define reusable fonts and colors for headings, table headers, labels, and values.
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(30, 41, 59));
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 11, new Color(100, 116, 139));
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.BLACK);
        Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 11, Color.BLACK);

        // Add centered title and pay-period subtitle at the top of the page.
        Paragraph title = new Paragraph("WORKPULSE ERP — MONTHLY PAYSLIP", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        document.add(title);

        String formattedPeriod = run.getPayYear() + "-" + String.format("%02d", run.getPayMonth());
        Paragraph period = new Paragraph(
                "Pay Period: " + formattedPeriod + "  |  Payslip #" + payslip.getId(),
                subFont
        );
        period.setAlignment(Element.ALIGN_CENTER);
        period.setSpacingAfter(20f);
        document.add(period);

        // Build a 2-column table for employee metadata and attendance summary.
        PdfPTable empTable = new PdfPTable(2);
        empTable.setWidthPercentage(100);
        empTable.setSpacingAfter(18f);
        addRow(empTable, "Employee Name", employee.getFullName(), labelFont, valueFont);
        addRow(empTable, "Employee Code", employee.getEmployeeCode(), labelFont, valueFont);
        addRow(empTable, "Email", employee.getEmail(), labelFont, valueFont);
        addRow(empTable, "Designation", employee.getDesignation(), labelFont, valueFont);
        addRow(empTable, "Working Days", String.valueOf(payslip.getWorkingDays()), labelFont, valueFont);
        addRow(empTable, "Unpaid Days", payslip.getUnpaidDays().toPlainString(), labelFont, valueFont);
        document.add(empTable);

        // Build a 2-column table for earnings, deductions, and final net pay.
        PdfPTable payTable = new PdfPTable(2);
        payTable.setWidthPercentage(100);
        payTable.setSpacingAfter(20f);

        // Style the header row with an indigo background and white bold text.
        Color headerBg = new Color(79, 70, 229);
        PdfPCell h1 = new PdfPCell(new Phrase("Component", headerFont));
        h1.setBackgroundColor(headerBg);
        h1.setPadding(8f);

        PdfPCell h2 = new PdfPCell(new Phrase("Amount", headerFont));
        h2.setBackgroundColor(headerBg);
        h2.setPadding(8f);
        h2.setHorizontalAlignment(Element.ALIGN_RIGHT);

        payTable.addCell(h1);
        payTable.addCell(h2);

        // Populate each monetary line item right-aligned in the second column.
        addMoneyRow(payTable, "Gross Pay (Basic + Allowances)", payslip.getGrossPay(), valueFont, valueFont);
        addMoneyRow(payTable, "Unpaid Leave / Absent Deduction", payslip.getUnpaidDeduction(), valueFont, valueFont);
        addMoneyRow(payTable, "Tax Deduction", payslip.getTaxDeduction(), valueFont, valueFont);
        addMoneyRow(payTable, "NET PAY", payslip.getNetPay(), labelFont, labelFont);
        document.add(payTable);

        // Add footer showing who executed the payroll run.
        Paragraph footer = new Paragraph(
                "Generated by WorkPulse HR & Payroll Engine | Run by: " + run.getRunBy(),
                subFont
        );
        footer.setAlignment(Element.ALIGN_CENTER);
        document.add(footer);

        // Closing the document flushes all PDF content into the ByteArrayOutputStream.
        document.close();
        return out.toByteArray();
    }

    /**
     * Appends a two-column text row to an OpenPDF table, substituting "-" for null values.
     */
    private void addRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, labelFont));
        c1.setPadding(6f);

        String displayValue = (value != null) ? value : "-";
        PdfPCell c2 = new PdfPCell(new Phrase(displayValue, valueFont));
        c2.setPadding(6f);

        table.addCell(c1);
        table.addCell(c2);
    }

    /**
     * Appends a two-column currency row to an OpenPDF table with the amount right-aligned.
     */
    private void addMoneyRow(PdfPTable table, String label, BigDecimal amount, Font labelFont, Font valueFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, labelFont));
        c1.setPadding(7f);

        PdfPCell c2 = new PdfPCell(new Phrase("$" + amount.toPlainString(), valueFont));
        c2.setPadding(7f);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);

        table.addCell(c1);
        table.addCell(c2);
    }
}
