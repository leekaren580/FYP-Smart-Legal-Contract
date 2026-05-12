package com.contractautomation.solidity;

import com.contractautomation.solidity.ast.*;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

public class SolidityCodePrinter {

    public String print(SoliditySourceUnit unit) {
        List<String> lines = new ArrayList<>();

        lines.add("// SPDX-License-Identifier: " + unit.spdxLicense());
        lines.add(unit.pragma());
        lines.add("");

        for (String imp : unit.imports()) {
            lines.add("import \"" + imp + "\";");
        }
        if (!unit.imports().isEmpty()) {
            lines.add("");
        }

        SolidityContract contract = unit.contract();
        String contractHeader = "contract " + contract.name() + formatBases(contract.bases()) + " {";
        lines.add(contractHeader);

        for (String enumDef : contract.enums()) {
            lines.add(indent(enumDef));
        }
        if (!contract.enums().isEmpty()) {
            lines.add("");
        }

        for (SolidityStateVariable var : contract.stateVariables()) {
            String decl = var.type() + " " + var.visibility() + (var.constant() ? " constant" : "") + " " + var.name();
            if (var.initializer() != null && !var.initializer().isBlank()) {
                decl += " = " + var.initializer();
            }
            decl += ";";
            lines.add(indent(decl));
        }
        if (!contract.stateVariables().isEmpty()) {
            lines.add("");
        }

        for (SolidityEvent event : contract.events()) {
            StringJoiner params = new StringJoiner(", ");
            for (String p : event.parameters()) {
                params.add(p);
            }
            lines.add(indent("event " + event.name() + "(" + params + ");"));
        }
        if (!contract.events().isEmpty()) {
            lines.add("");
        }

        SolidityConstructor ctor = contract.constructor();
        if (ctor != null) {
            String ctorHeader = "constructor()";
            if (!ctor.baseConstructorCalls().isEmpty()) {
                ctorHeader += " " + String.join(" ", ctor.baseConstructorCalls());
            }
            ctorHeader += " {";
            lines.add(indent(ctorHeader));
            for (String bodyLine : ctor.bodyLines()) {
                lines.add(indent(indent(bodyLine)));
            }
            lines.add(indent("}"));
            lines.add("");
        }

        for (SolidityFunction fn : contract.functions()) {
            lines.addAll(printFunction(fn));
            lines.add("");
        }
        if (!contract.functions().isEmpty()) {
            lines.remove(lines.size() - 1);
        }

        lines.add("}");
        lines.add("");

        return String.join("\n", lines);
    }

    private List<String> printFunction(SolidityFunction fn) {
        List<String> lines = new ArrayList<>();

        StringJoiner params = new StringJoiner(", ");
        for (SolidityParameter p : fn.parameters()) {
            params.add(p.type() + " " + p.name());
        }

        StringBuilder signature = new StringBuilder();
        signature.append("function ").append(fn.name()).append("(").append(params).append(")");
        signature.append(" ").append(fn.visibility());
        if (fn.stateMutability() != null && !fn.stateMutability().isBlank()) {
            signature.append(" ").append(fn.stateMutability());
        }
        for (String mod : fn.modifiers()) {
            signature.append(" ").append(mod);
        }
        if (!fn.returns().isEmpty()) {
            signature.append(" returns (").append(String.join(", ", fn.returns())).append(")");
        }
        signature.append(" {");

        lines.add(indent(signature.toString()));
        for (String bodyLine : fn.bodyLines()) {
            lines.add(indent(indent(bodyLine)));
        }
        lines.add(indent("}"));
        return lines;
    }

    private String formatBases(List<String> bases) {
        if (bases == null || bases.isEmpty()) {
            return "";
        }
        return " is " + String.join(", ", bases);
    }

    private String indent(String s) {
        return "    " + s;
    }
}

