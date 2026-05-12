package com.contractautomation.solidity.ast;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record SoliditySourceUnit(
    String spdxLicense,
    String pragma,
    List<String> imports,
    SolidityContract contract
) {
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("spdx", spdxLicense);
        map.put("pragma", pragma);
        map.put("imports", imports);
        map.put("contract", contract);
        return map;
    }
}

