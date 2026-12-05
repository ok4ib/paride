package com.ok4ib.paride.model.parsing;

import com.ok4ib.paride.model.ParsingMethod;

public record ParsingReport(
        ParsingMethod detectedMethod,
        boolean incompleteDocument,
        int numberOfEntries
) {
    
    public ParsingReport {
    	detectedMethod = (detectedMethod != null) ? detectedMethod : ParsingMethod.UNKNOWN;
    }
}