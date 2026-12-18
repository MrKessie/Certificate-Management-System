package com.cms.Service;

import com.cms.Model.Certificate;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Makes a print copy of a certificate PDF with a verification panel in the bottom-right corner of the
 * first page: a QR code that opens the public verification page, the code itself and the address.
 * The stored PDF is never changed.
 */
@Service
public class CertificateStampService {

    private static final float QR_SIZE = 64;
    private static final float MARGIN = 18;

    private final QrCodeService qrCodeService;
    private final PublicLinks publicLinks;

    public CertificateStampService(QrCodeService qrCodeService, PublicLinks publicLinks) {
        this.qrCodeService = qrCodeService;
        this.publicLinks = publicLinks;
    }

    public byte[] stamp(Path pdf, Certificate certificate) throws IOException {
        String code = certificate.getVerificationCode();
        try (PDDocument document = PDDocument.load(pdf.toFile());
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = document.getPage(0);
            PDRectangle box = page.getCropBox();
            PDImageXObject qr = LosslessFactory.createFromImage(document,
                    qrCodeService.image(publicLinks.verifyPage(code), 300));

            float x = box.getUpperRightX() - MARGIN - QR_SIZE;
            float y = box.getLowerLeftY() + MARGIN + 16;
            String line1 = "Verify at " + publicLinks.verifyPage();
            String line2 = "Code: " + code;
            float fontSize = 6.5f;
            float textWidth = Math.max(PDType1Font.HELVETICA.getStringWidth(line1),
                    PDType1Font.HELVETICA_BOLD.getStringWidth(line2)) / 1000 * fontSize;
            float right = box.getUpperRightX() - MARGIN;

            try (PDPageContentStream content = new PDPageContentStream(document, page,
                    PDPageContentStream.AppendMode.APPEND, true, true)) {
                // White backing so the panel stays readable on a patterned certificate
                content.setNonStrokingColor(1f, 1f, 1f);
                float panelWidth = Math.max(QR_SIZE, textWidth) + 8;
                content.addRect(right - panelWidth + 4, y - 18, panelWidth, QR_SIZE + 22);
                content.fill();

                content.drawImage(qr, x, y, QR_SIZE, QR_SIZE);
                content.setNonStrokingColor(0f, 0f, 0f);
                content.beginText();
                content.setFont(PDType1Font.HELVETICA_BOLD, fontSize);
                content.newLineAtOffset(right - PDType1Font.HELVETICA_BOLD.getStringWidth(line2) / 1000 * fontSize, y - 7);
                content.showText(line2);
                content.endText();
                content.beginText();
                content.setFont(PDType1Font.HELVETICA, fontSize);
                content.newLineAtOffset(right - PDType1Font.HELVETICA.getStringWidth(line1) / 1000 * fontSize, y - 15);
                content.showText(line1);
                content.endText();
            }
            document.save(out);
            return out.toByteArray();
        }
    }
}
