package com.vocab.collector.service;

import com.vocab.collector.dto.VocabDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExportService {

    private final VocabService vocabService;

    @Transactional(readOnly = true)
    public byte[] generateCsv(String userSub) {
        // Fetch all items
        List<VocabDto> items = vocabService.sync(userSub, null);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
                PrintWriter writer = new PrintWriter(baos, true, StandardCharsets.UTF_8)) {

            // Add BOM for Excel compatibility
            baos.write(0xEF);
            baos.write(0xBB);
            baos.write(0xBF);

            // Header
            writer.println(
                    "word,translation,context,url,page_title,added_at,times_seen,last_seen,tags,note,updated_at");

            // Data
            for (VocabDto item : items) {
                writer.println(formatCsvLine(item));
            }
            writer.flush();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate CSV", e);
        }
    }

    private String formatCsvLine(VocabDto item) {
        StringBuilder sb = new StringBuilder();
        sb.append(escape(item.getWord())).append(",");
        sb.append(escape(item.getTranslation())).append(",");
        sb.append(escape(item.getContextSentence())).append(",");
        sb.append(escape(item.getUrl())).append(",");
        sb.append(escape(item.getPageTitle())).append(",");
        sb.append(item.getAddedAt()).append(",");
        sb.append(item.getTimesSeen()).append(",");
        sb.append(item.getLastSeenAt()).append(",");
        sb.append(escape(item.getTags() != null ? String.join(";", item.getTags()) : "")).append(",");
        sb.append("").append(","); // note placeholder
        sb.append(item.getUpdatedAt());
        return sb.toString();
    }

    private String escape(String field) {
        if (field == null)
            return "";
        String escaped = field.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\n") || escaped.contains("\"")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
