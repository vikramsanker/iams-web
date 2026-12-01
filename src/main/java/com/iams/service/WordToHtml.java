package com.iams.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.util.Base64;
import java.util.Locale;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.BodyElementType;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.UnderlinePatterns;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFHyperlink;
import org.apache.poi.xwpf.usermodel.XWPFHyperlinkRun;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFPicture;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFStyle;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.web.util.HtmlUtils;

/**
 * Turns a Word document into simple HTML for reading in the browser: headings, paragraphs, bold,
 * italic and underline, bulleted and numbered lists, tables, links and pictures. Layout details such
 * as fonts, headers, footers and page breaks are left out; users can download the original for those.
 *
 * <p>All text is HTML-escaped here and nothing from the document is passed through as markup, so a
 * document can't inject scripts into the page.
 */
public final class WordToHtml {

    private static final long MAX_IMAGE_BYTES = 3L * 1024 * 1024;

    private WordToHtml() {}

    public static String convert(byte[] data, boolean isDocx) throws IOException {
        return isDocx ? docx(data) : doc(data);
    }

    // ---- .docx ----------------------------------------------------------------------------------

    static String docx(byte[] data) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(data))) {
            StringBuilder html = new StringBuilder();
            body(doc, doc.getBodyElements(), html);
            return html.toString();
        }
    }

    private static void body(XWPFDocument doc, java.util.List<IBodyElement> elements, StringBuilder html) {
        String openList = null; // "ul" or "ol" while inside a list
        for (IBodyElement element : elements) {
            if (element.getElementType() == BodyElementType.PARAGRAPH) {
                XWPFParagraph p = (XWPFParagraph) element;
                String list = listType(p);
                if (openList != null && !openList.equals(list)) {
                    html.append("</").append(openList).append(">\n");
                    openList = null;
                }
                if (list != null) {
                    if (openList == null) {
                        html.append('<').append(list).append(">\n");
                        openList = list;
                    }
                    html.append("<li>").append(runs(doc, p)).append("</li>\n");
                } else {
                    paragraph(doc, p, html);
                }
            } else if (element.getElementType() == BodyElementType.TABLE) {
                if (openList != null) {
                    html.append("</").append(openList).append(">\n");
                    openList = null;
                }
                table(doc, (XWPFTable) element, html);
            }
        }
        if (openList != null) html.append("</").append(openList).append(">\n");
    }

    private static String listType(XWPFParagraph p) {
        BigInteger numId = p.getNumID();
        if (numId == null) return null;
        String fmt = p.getNumFmt();
        return fmt == null || "bullet".equalsIgnoreCase(fmt) || "none".equalsIgnoreCase(fmt) ? "ul" : "ol";
    }

    private static void paragraph(XWPFDocument doc, XWPFParagraph p, StringBuilder html) {
        String content = runs(doc, p);
        String tag = headingTag(doc, p);
        if (content.isBlank() && tag.equals("p")) {
            return; // skip empty spacing paragraphs
        }
        html.append('<').append(tag);
        if (p.getAlignment() == ParagraphAlignment.CENTER) html.append(" class=\"center\"");
        else if (p.getAlignment() == ParagraphAlignment.RIGHT) html.append(" class=\"right\"");
        html.append('>').append(content).append("</").append(tag).append(">\n");
    }

    private static String headingTag(XWPFDocument doc, XWPFParagraph p) {
        String styleId = p.getStyleID();
        if (styleId == null) return "p";
        String name = styleId;
        if (doc.getStyles() != null) {
            XWPFStyle style = doc.getStyles().getStyle(styleId);
            if (style != null && style.getName() != null) name = style.getName();
        }
        String n = name.toLowerCase(Locale.ROOT).replace(" ", "");
        if (n.equals("title")) return "h1";
        if (n.equals("subtitle")) return "h2";
        if (n.startsWith("heading")) {
            String level = n.substring("heading".length());
            if (level.matches("[1-6]")) return "h" + Math.min(6, Integer.parseInt(level) + 1);
        }
        return "p";
    }

    private static String runs(XWPFDocument doc, XWPFParagraph p) {
        StringBuilder out = new StringBuilder();
        for (XWPFRun run : p.getRuns()) {
            for (XWPFPicture pic : run.getEmbeddedPictures()) {
                byte[] bytes = pic.getPictureData() == null ? null : pic.getPictureData().getData();
                String mime = pic.getPictureData() == null ? null : imageType(pic.getPictureData().suggestFileExtension());
                if (bytes != null && mime != null && bytes.length <= MAX_IMAGE_BYTES) {
                    out.append("<img alt=\"\" src=\"data:").append(mime).append(";base64,")
                       .append(Base64.getEncoder().encodeToString(bytes)).append("\">");
                }
            }
            String text = run.text();
            if (text == null || text.isEmpty()) continue;
            String t = HtmlUtils.htmlEscape(text).replace("\n", "<br>").replace("\t", "&emsp;");
            if (run.isBold()) t = "<strong>" + t + "</strong>";
            if (run.isItalic()) t = "<em>" + t + "</em>";
            if (run.getUnderline() != null && run.getUnderline() != UnderlinePatterns.NONE) t = "<u>" + t + "</u>";
            if (run instanceof XWPFHyperlinkRun link) {
                XWPFHyperlink target = link.getHyperlink(doc);
                String url = target == null ? null : target.getURL();
                if (url != null && (url.startsWith("https://") || url.startsWith("http://"))) {
                    t = "<a href=\"" + HtmlUtils.htmlEscape(url) + "\" target=\"_blank\" rel=\"noopener noreferrer\">" + t + "</a>";
                }
            }
            out.append(t);
        }
        return out.toString();
    }

    private static void table(XWPFDocument doc, XWPFTable table, StringBuilder html) {
        html.append("<table>\n");
        boolean first = true;
        for (XWPFTableRow row : table.getRows()) {
            html.append("<tr>");
            for (XWPFTableCell cell : row.getTableCells()) {
                String tag = first ? "th" : "td";
                StringBuilder inner = new StringBuilder();
                body(doc, cell.getBodyElements(), inner);
                html.append('<').append(tag).append('>').append(inner).append("</").append(tag).append('>');
            }
            html.append("</tr>\n");
            first = false;
        }
        html.append("</table>\n");
    }

    private static String imageType(String extension) {
        if (extension == null) return null;
        return switch (extension.toLowerCase(Locale.ROOT)) {
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "gif" -> "image/gif";
            case "bmp" -> "image/bmp";
            default -> null; // e.g. EMF/WMF, which browsers can't show
        };
    }

    // ---- .doc (Word 97-2003) --------------------------------------------------------------------

    static String doc(byte[] data) throws IOException {
        try (HWPFDocument doc = new HWPFDocument(new ByteArrayInputStream(data));
             WordExtractor extractor = new WordExtractor(doc)) {
            StringBuilder html = new StringBuilder();
            for (String para : extractor.getParagraphText()) {
                String text = WordExtractor.stripFields(para).strip();
                if (text.isEmpty()) continue;
                html.append("<p>").append(HtmlUtils.htmlEscape(text).replace("\t", "&emsp;")).append("</p>\n");
            }
            return html.toString();
        }
    }
}
