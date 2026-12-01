package com.iams;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.iams.domain.*;
import com.iams.repo.*;
import com.iams.security.IamsUserDetailsService;
import java.io.ByteArrayOutputStream;
import java.util.EnumSet;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class SopTest {

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired AppRoleRepository roles;
    @Autowired SopDocumentRepository sops;
    @Autowired PasswordEncoder encoder;
    @Autowired IamsUserDetailsService userDetails;
    @Autowired TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        AppUser admin = users.findByUsername("admin").orElseThrow();
        admin.setMustChangePassword(false);
        users.save(admin);
        AppRole staff = new AppRole();
        staff.setName("Staff");
        roles.save(staff);
        AppUser u = new AppUser();
        u.setUsername("staff");
        u.setRole(staff);
        u.setPasswordHash(encoder.encode("Correct-Horse-9"));
        u.setMustChangePassword(false);
        users.save(u);
    }

    private RequestPostProcessor as(String username) {
        return user(userDetails.loadUserByUsername(username));
    }

    static byte[] wordFile(String heading, String body) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XWPFParagraph h = doc.createParagraph();
            h.setStyle("Heading1");
            h.createRun().setText(heading);
            XWPFParagraph p = doc.createParagraph();
            p.createRun().setText(body);
            var bold = p.createRun();
            bold.setBold(true);
            bold.setText(" Important.");
            var table = doc.createTable(2, 2);
            table.getRow(0).getCell(0).setText("Role");
            table.getRow(1).getCell(0).setText("Operator");
            doc.write(out);
            return out.toByteArray();
        }
    }

    static final byte[] PDF = "%PDF-1.4\n1 0 obj << /Type /Catalog >> endobj\ntrailer << /Root 1 0 R >>\n%%EOF\n".getBytes();

    private Long upload(String docNo, MockMultipartFile file) throws Exception {
        mvc.perform(multipart("/sop-manage/new").file(file).with(as("admin")).with(csrf())
                .param("docNo", docNo).param("title", "Title of " + docNo).param("type", "SOP")
                .param("revision", "1").param("effectiveDate", "2026-01-05").param("reviewDate", "2027-01-05"))
            .andExpect(status().is3xxRedirection());
        return sops.findAll().stream().filter(d -> d.getDocNo().equals(docNo)).findFirst().orElseThrow().getId();
    }

    @Test
    void uploadViewAndReviseDocuments() throws Exception {
        Long wordId = upload("SOP-W-001", new MockMultipartFile("file", "cleaning.docx",
                "application/octet-stream", wordFile("Cleaning steps", "Wipe <script>alert(1)</script> surfaces.")));
        Long pdfId = upload("SOP-P-001", new MockMultipartFile("file", "lockout.pdf", "application/pdf", PDF));

        // Everyone can open the library and read documents in the frame.
        mvc.perform(get("/sops").with(as("staff"))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("SOP-W-001")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"sop-viewer\"")));
        mvc.perform(get("/sops/" + wordId + "/view").with(as("staff")))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Cleaning steps")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("<strong> Important.</strong>")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("&lt;script&gt;")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("<script>alert"))));
        mvc.perform(get("/sops/" + pdfId + "/view").with(as("staff")))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"pdf\"")));

        Long pdfRev = tx.execute(st -> sops.findById(pdfId).orElseThrow().getCurrent().getId());
        Long wordRev1 = tx.execute(st -> sops.findById(wordId).orElseThrow().getCurrent().getId());
        mvc.perform(get("/sops/" + pdfId + "/revisions/" + pdfRev + "/file").param("inline", "true").with(as("staff")))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "application/pdf"))
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("inline")));
        // Word files are never served inline.
        mvc.perform(get("/sops/" + wordId + "/revisions/" + wordRev1 + "/file").param("inline", "true").with(as("staff")))
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")));

        // Only document controllers manage documents.
        mvc.perform(get("/sop-manage").with(as("staff"))).andExpect(status().isForbidden());
        mvc.perform(get("/sop-manage").with(as("admin"))).andExpect(status().isOk());
        mvc.perform(get("/sop-manage/export").with(as("admin"))).andExpect(status().isOk());

        // New revision: the old one is kept but only controllers can open it.
        mvc.perform(multipart("/sop-manage/" + wordId + "/revise")
                .file(new MockMultipartFile("file", "cleaning-v2.docx", "application/octet-stream", wordFile("Cleaning v2", "Updated.")))
                .with(as("admin")).with(csrf())
                .param("revision", "2").param("effectiveDate", "2026-06-01").param("changeNote", "New chemicals"))
            .andExpect(status().is3xxRedirection());
        String currentRev = tx.execute(st -> sops.findById(wordId).orElseThrow().getCurrent().getRevision());
        assertThat(currentRev).isEqualTo("2");
        mvc.perform(get("/sops/" + wordId + "/view").with(as("staff")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Cleaning v2")));
        mvc.perform(get("/sops/" + wordId + "/revisions/" + wordRev1 + "/view").with(as("staff"))).andExpect(status().isNotFound());
        mvc.perform(get("/sops/" + wordId + "/revisions/" + wordRev1 + "/view").with(as("admin")))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("superseded revision")));

        // Withdrawn documents disappear for everyone but controllers.
        mvc.perform(post("/sop-manage/" + pdfId + "/withdraw").with(as("admin")).with(csrf()));
        mvc.perform(get("/sops/" + pdfId + "/view").with(as("staff"))).andExpect(status().isNotFound());
        mvc.perform(get("/sops").with(as("staff")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("SOP-P-001"))));
    }

    @Test
    void onlyRealPdfAndWordFilesAreAccepted() throws Exception {
        mvc.perform(multipart("/sop-manage/new")
                .file(new MockMultipartFile("file", "fake.pdf", "application/pdf", "MZ this is an exe".getBytes()))
                .with(as("admin")).with(csrf())
                .param("docNo", "SOP-X").param("title", "Fake").param("type", "SOP")
                .param("revision", "1").param("effectiveDate", "2026-01-05"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Upload a PDF")));
        mvc.perform(multipart("/sop-manage/new")
                .file(new MockMultipartFile("file", "notes.txt", "text/plain", "hello".getBytes()))
                .with(as("admin")).with(csrf())
                .param("docNo", "SOP-Y").param("title", "Text").param("type", "SOP")
                .param("revision", "1").param("effectiveDate", "2026-01-05"))
            .andExpect(status().isOk());
        assertThat(sops.count()).isZero();
    }
}
