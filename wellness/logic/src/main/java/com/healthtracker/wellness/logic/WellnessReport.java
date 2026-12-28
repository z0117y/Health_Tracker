package com.healthtracker.wellness.logic;

import com.healthtracker.wellness.api.Wellness;
import com.healthtracker.wellness.api.Wellness.Day;
import com.healthtracker.wellness.api.Wellness.Summary;
import com.healthtracker.wellness.api.Wellness.Trend;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WellnessReport {
    private WellnessReport() {
    }

    public static byte[] csv(Summary summary) {
        StringBuilder csv = new StringBuilder(Wellness.CSV_HEADER).append("\r\n");
        for (Day day : summary.records()) {
            csv.append(String.format(Locale.ROOT, "%s,%d,%d,%d,%s,%d\r\n", day.date(), day.steps(), day.calories(),
                    day.heartRate(), day.sleep(), day.water()));
        }
        return csv.toString().getBytes(StandardCharsets.US_ASCII);
    }

    public static byte[] pdf(Summary summary) {
        List<String> lines = new ArrayList<>();
        lines.add("WellTrack wellness report");
        lines.add(summary.from() + " to " + summary.through());
        lines.add(summary.records().size() + " days logged");
        lines.add("");
        for (Trend trend : summary.trends()) {
            String change = trend.changePercent() == null ? "no previous comparison"
                    : String.format(Locale.ROOT, "%+.1f%% vs previous period", trend.changePercent());
            lines.add(String.format(Locale.ROOT, "%-16s %10.1f %-6s %s",
                    trend.metric(), trend.average(), trend.unit(), change));
        }
        lines.add("");
        lines.add("Date          Steps  kcal   BPM  Sleep h  Water ml");
        for (Day day : summary.records()) {
            lines.add(String.format(Locale.ROOT, "%s   %7d %5d  %4s  %7.1f   %7d", day.date(),
                    day.steps(), day.calories(), day.heartRate() == 0 ? "-" : day.heartRate(), day.sleep(), day.water()));
        }
        if (summary.records().isEmpty()) lines.add("No records in this period.");
        return singlePage(lines);
    }

    // The report is at most 42 lines and uses the PDF standard Courier font.
    private static byte[] singlePage(List<String> lines) {
        StringBuilder page = new StringBuilder("BT /F1 11 Tf 46 790 Td 16 TL\n");
        for (String line : lines) {
            String escaped = line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
            page.append('(').append(escaped).append(") Tj T*\n");
        }
        page.append("ET\n");

        List<String> objects = List.of("<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Count 1 /Kids [3 0 R] >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                        + "/Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>",
                "<< /Length " + page.length() + " >>\nstream\n" + page + "endstream");

        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < objects.size(); i++) {
            offsets.add(pdf.length());
            pdf.append(i + 1).append(" 0 obj\n").append(objects.get(i)).append("\nendobj\n");
        }
        int xref = pdf.length();
        pdf.append("xref\n0 6\n0000000000 65535 f \n");
        offsets.forEach(offset -> pdf.append(String.format(Locale.ROOT, "%010d 00000 n \n", offset)));
        pdf.append("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        return pdf.toString().getBytes(StandardCharsets.US_ASCII);
    }
}
