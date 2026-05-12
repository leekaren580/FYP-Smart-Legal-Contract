package com.contractautomation.solidity.ast;

import java.util.List;

public record SolidityEvent(
    String name,
    List<String> parameters
) {
}

