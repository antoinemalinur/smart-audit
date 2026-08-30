package com.smartaudit.security;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependencyCheckSuppressionPolicyTest {

    private static final Path SUPPRESSIONS = Path.of("dependency-check-suppressions.xml");
    private static final int MAX_SUPPRESSION_DAYS = 90;

    @Test
    void everySuppressionIsJustifiedScopedAndShortLived() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        Document document = factory.newDocumentBuilder().parse(SUPPRESSIONS.toFile());
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        var suppressions = document.getElementsByTagNameNS("*", "suppress");
        for (int index = 0; index < suppressions.getLength(); index++) {
            Element suppression = (Element) suppressions.item(index);
            String label = "suppression #" + (index + 1);

            assertFalse(textOf(suppression, "notes").isBlank(),
                    label + " doit contenir une justification dans <notes>");
            assertTrue(hasAny(suppression, "cve", "vulnerabilityName"),
                    label + " doit identifier précisément une vulnérabilité");
            assertTrue(hasAny(suppression, "gav", "packageUrl", "sha1", "filePath"),
                    label + " doit cibler précisément un composant");

            String until = suppression.getAttribute("until");
            assertFalse(until.isBlank(), label + " doit définir une date d'expiration");
            LocalDate expiry = LocalDate.parse(until, DateTimeFormatter.ISO_OFFSET_DATE);
            assertTrue(expiry.isAfter(today), label + " est expirée depuis le " + expiry);
            assertFalse(expiry.isAfter(today.plusDays(MAX_SUPPRESSION_DAYS)),
                    label + " ne doit pas dépasser 90 jours");
        }
    }

    private static boolean hasAny(Element suppression, String... localNames) {
        for (String localName : localNames) {
            var nodes = suppression.getElementsByTagNameNS("*", localName);
            for (int index = 0; index < nodes.getLength(); index++) {
                if (!nodes.item(index).getTextContent().isBlank()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String textOf(Element suppression, String localName) {
        var nodes = suppression.getElementsByTagNameNS("*", localName);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }
}
