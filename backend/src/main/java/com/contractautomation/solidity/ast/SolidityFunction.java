package com.contractautomation.solidity.ast;

import java.util.List;

public record SolidityFunction(
    String name,
    List<SolidityParameter> parameters,
    String visibility,
    String stateMutability,
    List<String> modifiers,
    List<String> returns,
    List<String> bodyLines
) {
}

