package com.contractautomation.solidity.ast;

import java.util.List;

public record SolidityConstructor(
    List<String> baseConstructorCalls,
    List<String> bodyLines
) {
}

