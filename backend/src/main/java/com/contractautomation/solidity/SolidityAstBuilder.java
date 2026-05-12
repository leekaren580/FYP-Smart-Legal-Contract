package com.contractautomation.solidity;

import com.contractautomation.model.ContractAST;
import com.contractautomation.solidity.ast.*;
import com.contractautomation.service.DslValueNormalizer;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public class SolidityAstBuilder {

    private static final String OZ_OWNABLE = "@openzeppelin/contracts/access/Ownable.sol";
    private static final String OZ_REENTRANCY = "@openzeppelin/contracts/utils/ReentrancyGuard.sol";
    private static final String OZ_PAUSABLE = "@openzeppelin/contracts/utils/Pausable.sol";

    public SoliditySourceUnit build(ContractAST dslAst) {
        String contractName = sanitizeIdentifier(Optional.ofNullable(dslAst.getContractName()).orElse("GeneratedContract"));

        List<String> imports = List.of(OZ_OWNABLE, OZ_REENTRANCY, OZ_PAUSABLE);
        List<String> bases = List.of("Ownable", "ReentrancyGuard", "Pausable");

        List<String> enums = List.of("enum Status { Draft, Active, Completed, Disputed, Cancelled }");
        List<SolidityStateVariable> stateVars = new ArrayList<>();
        List<SolidityEvent> events = new ArrayList<>();
        List<SolidityFunction> functions = new ArrayList<>();

        stateVars.add(new SolidityStateVariable("Status", "status", "public", false, "Status.Draft"));

        Map<String, String> parties = new LinkedHashMap<>(dslAst.getParties());
        for (Map.Entry<String, String> entry : parties.entrySet()) {
            String role = sanitizeIdentifier(entry.getKey());
            String addressLiteral = normalizeAddressLiteral(entry.getValue());
            stateVars.add(new SolidityStateVariable("address", role, "public", false, addressLiteral));
        }

        Map<String, Object> normalizedTerms = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : dslAst.getTerms().entrySet()) {
            normalizedTerms.put(entry.getKey(), DslValueNormalizer.normalize(entry.getValue()));
        }

        for (Map.Entry<String, Object> entry : normalizedTerms.entrySet()) {
            SolidityStateVariable var = toStateVariable(entry.getKey(), entry.getValue());
            if (var != null) {
                stateVars.add(var);
            }
        }

        for (Map.Entry<String, Boolean> entry : dslAst.getConditions().entrySet()) {
            String key = sanitizeIdentifier(entry.getKey());
            boolean value = Boolean.TRUE.equals(entry.getValue());
            stateVars.add(new SolidityStateVariable("bool", key, "public", false, value ? "true" : "false"));
        }

        Map<String, Object> normalizedPenalties = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : dslAst.getPenalties().entrySet()) {
            normalizedPenalties.put(entry.getKey(), DslValueNormalizer.normalize(entry.getValue()));
        }

        for (Map.Entry<String, Object> entry : normalizedPenalties.entrySet()) {
            SolidityStateVariable var = toStateVariable("penalty_" + entry.getKey(), entry.getValue());
            if (var != null) {
                stateVars.add(var);
            }
        }

        Map<String, Object> normalizedDispute = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : dslAst.getDisputeResolution().entrySet()) {
            normalizedDispute.put(entry.getKey(), DslValueNormalizer.normalize(entry.getValue()));
        }

        for (Map.Entry<String, Object> entry : normalizedDispute.entrySet()) {
            SolidityStateVariable var = toStateVariable("dispute_" + entry.getKey(), entry.getValue());
            if (var != null) {
                stateVars.add(var);
            }
        }

        boolean paymentRequired = Boolean.TRUE.equals(dslAst.getConditions().get("payment_required"));
        BigInteger paymentAmount = inferPaymentAmount(normalizedTerms);
        if (paymentRequired) {
            String payerVar = inferPayerVariable(parties);
            String payeeVar = inferPayeeVariable(parties);
            stateVars.add(new SolidityStateVariable("address", "payer", "public", false, payerVar));
            stateVars.add(new SolidityStateVariable("address", "payee", "public", false, payeeVar));
            stateVars.add(new SolidityStateVariable("uint256", "paymentAmount", "public", false, paymentAmount.toString()));
        }

        events.add(new SolidityEvent("StatusChanged", List.of("Status indexed previousStatus", "Status indexed newStatus")));
        events.add(new SolidityEvent("DisputeRaised", List.of("address indexed by")));
        if (paymentRequired) {
            events.add(new SolidityEvent("PaymentDeposited", List.of("address indexed from", "uint256 amount")));
        }

        SolidityConstructor constructor = new SolidityConstructor(
            List.of("Ownable(msg.sender)"),
            List.of("status = Status.Draft;")
        );

        functions.add(new SolidityFunction(
            "pause",
            List.of(),
            "external",
            "",
            List.of("onlyOwner"),
            List.of(),
            List.of("_pause();")
        ));

        functions.add(new SolidityFunction(
            "unpause",
            List.of(),
            "external",
            "",
            List.of("onlyOwner"),
            List.of(),
            List.of("_unpause();")
        ));

        functions.add(new SolidityFunction(
            "activate",
            List.of(),
            "external",
            "",
            List.of("onlyOwner", "whenNotPaused"),
            List.of(),
            List.of(
                "require(status == Status.Draft, \"Invalid status\");",
                "Status previous = status;",
                "status = Status.Active;",
                "emit StatusChanged(previous, status);"
            )
        ));

        functions.add(new SolidityFunction(
            "markCompleted",
            List.of(),
            "external",
            "",
            List.of("onlyOwner", "whenNotPaused"),
            List.of(),
            List.of(
                "require(status == Status.Active, \"Invalid status\");",
                "Status previous = status;",
                "status = Status.Completed;",
                "emit StatusChanged(previous, status);"
            )
        ));

        functions.add(new SolidityFunction(
            "raiseDispute",
            List.of(),
            "external",
            "",
            List.of("whenNotPaused"),
            List.of(),
            List.of(
                "require(status == Status.Active, \"Invalid status\");",
                "Status previous = status;",
                "status = Status.Disputed;",
                "emit StatusChanged(previous, status);",
                "emit DisputeRaised(msg.sender);"
            )
        ));

        if (paymentRequired) {
            functions.add(buildDepositPaymentFunction(paymentAmount));
        }

        SolidityContract contract = new SolidityContract(
            contractName,
            bases,
            enums,
            stateVars,
            events,
            constructor,
            functions
        );

        return new SoliditySourceUnit(
            "MIT",
            "pragma solidity ^0.8.19;",
            imports,
            contract
        );
    }

    private SolidityFunction buildDepositPaymentFunction(BigInteger paymentAmount) {
        List<String> body = new ArrayList<>();
        body.add("require(status == Status.Active, \"Not active\");");
        body.add("require(msg.sender == payer, \"Only payer\");");
        if (paymentAmount.signum() > 0) {
            body.add("require(msg.value == paymentAmount, \"Incorrect amount\");");
        }
        body.add("emit PaymentDeposited(msg.sender, msg.value);");
        body.add("(bool ok, ) = payable(payee).call{value: msg.value}(\"\");");
        body.add("require(ok, \"Transfer failed\");");

        return new SolidityFunction(
            "depositPayment",
            List.of(),
            "external",
            "payable",
            List.of("nonReentrant", "whenNotPaused"),
            List.of(),
            body
        );
    }

    private SolidityStateVariable toStateVariable(String key, Object normalized) {
        String name = sanitizeIdentifier(key);
        if (name.isBlank()) {
            return null;
        }

        if (normalized instanceof Boolean b) {
            return new SolidityStateVariable("bool", name, "public", false, b ? "true" : "false");
        }
        if (normalized instanceof BigInteger bi) {
            return new SolidityStateVariable("uint256", name, "public", false, bi.toString());
        }
        if (normalized instanceof Number n) {
            return new SolidityStateVariable("uint256", name, "public", false, String.valueOf(n.longValue()));
        }
        if (normalized instanceof String s) {
            String trimmed = s.trim();
            if (trimmed.startsWith("0x") && trimmed.length() == 42) {
                return new SolidityStateVariable("address", name, "public", false, Eip55.toChecksumAddress(trimmed));
            }
            return new SolidityStateVariable("string", name, "public", false, quoteString(trimmed));
        }

        return new SolidityStateVariable("string", name, "public", false, quoteString(String.valueOf(normalized)));
    }

    private BigInteger inferPaymentAmount(Map<String, Object> normalizedTerms) {
        List<String> preferredKeys = List.of("price", "salary", "loan_amount", "rent", "hourly_rate");
        for (String key : preferredKeys) {
            if (normalizedTerms.containsKey(key)) {
                Object value = normalizedTerms.get(key);
                BigInteger bi = asBigInteger(value);
                if (bi != null) {
                    return bi;
                }
            }
        }
        return BigInteger.ZERO;
    }

    private BigInteger asBigInteger(Object value) {
        if (value instanceof BigInteger bi) return bi;
        if (value instanceof Number n) return BigInteger.valueOf(n.longValue());
        if (value instanceof String s) {
            try {
                return new BigInteger(s.trim());
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String inferPayerVariable(Map<String, String> parties) {
        for (String key : List.of("buyer", "employer", "client", "tenant", "borrower")) {
            if (parties.containsKey(key)) {
                return sanitizeIdentifier(key);
            }
        }
        return parties.keySet().stream().sorted().findFirst().map(this::sanitizeIdentifier).orElse("address(0)");
    }

    private String inferPayeeVariable(Map<String, String> parties) {
        for (String key : List.of("seller", "employee", "consultant", "landlord", "lender")) {
            if (parties.containsKey(key)) {
                return sanitizeIdentifier(key);
            }
        }
        List<String> sorted = parties.keySet().stream().sorted().collect(Collectors.toList());
        if (sorted.size() >= 2) {
            return sanitizeIdentifier(sorted.get(1));
        }
        return "address(0)";
    }

    private String normalizeAddressLiteral(String raw) {
        if (raw == null) return "address(0)";
        String trimmed = raw.trim();
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            trimmed = trimmed.substring(1, trimmed.length() - 1);
        }
        trimmed = trimmed.trim();
        if (trimmed.startsWith("0x") && trimmed.length() == 42) {
            return Eip55.toChecksumAddress(trimmed);
        }
        return "address(0)";
    }

    private String sanitizeIdentifier(String s) {
        if (s == null) return "";
        String trimmed = s.trim();
        if (trimmed.isEmpty()) return "";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_';
            if (ok) {
                out.append(c);
            } else {
                out.append('_');
            }
        }
        String candidate = out.toString();
        if (candidate.isBlank()) return "";
        if (candidate.charAt(0) >= '0' && candidate.charAt(0) <= '9') {
            candidate = "_" + candidate;
        }
        return candidate;
    }

    private String quoteString(String s) {
        String safe = Objects.toString(s, "");
        safe = safe.replace("\\", "\\\\").replace("\"", "\\\"");
        return "\"" + safe + "\"";
    }
}
