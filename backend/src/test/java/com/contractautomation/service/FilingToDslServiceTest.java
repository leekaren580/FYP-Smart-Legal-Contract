package com.contractautomation.service;

import com.contractautomation.model.TranslationResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class FilingToDslServiceTest {

    @Autowired
    private FilingToDslService filingToDslService;

    @Autowired
    private DSLTranslationService translationService;

    @Test
    void convertsSecLikeFilingIntoValidDslAndSolidity() {
        String url = "https://www.sec.gov/Archives/edgar/data/1782309/000149315225000999/form6-k.htm";
        String body = "<DOCUMENT>\n" +
                "<TYPE>6-K\n" +
                "<TEXT>\n" +
                "<HTML><HEAD><TITLE>Sample Filing</TITLE></HEAD><BODY>" +
                "Exact name of registrant as specified in its charter:\nTest Registrant Ltd.\n" +
                "Date of Report:\n2025-01-01\n" +
                "</BODY></HTML>\n" +
                "</TEXT>\n" +
                "</DOCUMENT>\n";

        FilingToDslService.GeneratedDslDetails generated = filingToDslService.convertFromUrl(url, body, "text/html");
        assertNotNull(generated);
        assertNotNull(generated.dslText());
        assertTrue(generated.dslText().contains("contract"));
        assertTrue(generated.dslText().contains("parties"));

        TranslationResult translation = translationService.translateDSLToSolidity(generated.dslText());
        assertTrue(translation.isSuccess(), () -> String.join("\n", translation.getErrors()));
        assertNotNull(translation.getSolidityCode());
        assertTrue(translation.getSolidityCode().contains("contract"));
    }
}
