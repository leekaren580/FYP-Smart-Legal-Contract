package com.contractautomation.solidity.ast;

public record SolidityStateVariable(
    String type,
    String name,
    String visibility,
    boolean constant,
    String initializer
) {
}

