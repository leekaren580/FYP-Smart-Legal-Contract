package com.contractautomation.solidity.ast;

import java.util.List;

public record SolidityContract(
    String name,
    List<String> bases,
    List<String> enums,
    List<SolidityStateVariable> stateVariables,
    List<SolidityEvent> events,
    SolidityConstructor constructor,
    List<SolidityFunction> functions
) {
}

