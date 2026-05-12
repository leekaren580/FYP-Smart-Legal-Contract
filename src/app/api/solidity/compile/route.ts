import { NextResponse } from 'next/server'
import path from 'path'
import fs from 'fs'
import solc from 'solc'

export const runtime = 'nodejs'

type CompileRequest = {
  sourceCode: string
  fileName?: string
}

type SolcMessage = {
  severity?: string
  formattedMessage?: string
  message?: string
}

type SolcContractOutput = {
  evm?: {
    bytecode?: {
      object?: string
    }
  }
}

type SolcOutput = {
  errors?: SolcMessage[]
  sources?: Record<string, { ast?: unknown }>
  contracts?: Record<string, Record<string, SolcContractOutput>>
}

function findImports(importPath: string): { contents?: string; error?: string } {
  try {
    if (path.isAbsolute(importPath)) {
      return { error: 'Absolute imports are not allowed' }
    }
    if (importPath.includes('..')) {
      return { error: 'Parent path imports are not allowed' }
    }
    if (!importPath.startsWith('@openzeppelin/')) {
      return { error: 'Only @openzeppelin imports are allowed' }
    }
    const resolved = path.join(process.cwd(), 'node_modules', importPath)
    const contents = fs.readFileSync(resolved, 'utf8')
    return { contents }
  } catch (e) {
    return { error: e instanceof Error ? e.message : 'Import not found' }
  }
}

function inferPrimaryContractName(sourceCode: string): string | null {
  const match = sourceCode.match(/\bcontract\s+([A-Za-z_][A-Za-z0-9_]*)\b/)
  return match?.[1] ?? null
}

export async function POST(req: Request) {
  let body: CompileRequest
  try {
    body = (await req.json()) as CompileRequest
  } catch {
    return NextResponse.json({ success: false, errors: ['Invalid JSON body'] }, { status: 400 })
  }

  if (!body.sourceCode || typeof body.sourceCode !== 'string') {
    return NextResponse.json({ success: false, errors: ['Missing sourceCode'] }, { status: 400 })
  }
  const maxSourceBytes = Number(process.env.SOLC_MAX_SOURCE_BYTES || 200000)
  if (Buffer.byteLength(body.sourceCode, 'utf8') > maxSourceBytes) {
    return NextResponse.json({ success: false, errors: ['Source too large'] }, { status: 413 })
  }

  const fileName = body.fileName && body.fileName.endsWith('.sol') ? body.fileName : 'Contract.sol'
  const contractName = inferPrimaryContractName(body.sourceCode)

  const input = {
    language: 'Solidity',
    sources: {
      [fileName]: {
        content: body.sourceCode,
      },
    },
    settings: {
      optimizer: { enabled: true, runs: 200 },
      outputSelection: {
        '*': {
          '*': ['abi', 'evm.bytecode.object', 'evm.deployedBytecode.object'],
          '': ['ast'],
        },
      },
    },
  }

  let output: SolcOutput
  try {
    output = JSON.parse(solc.compile(JSON.stringify(input), { import: findImports })) as SolcOutput
  } catch (e) {
    return NextResponse.json(
      { success: false, errors: [e instanceof Error ? e.message : 'Compilation failed'] },
      { status: 500 }
    )
  }

  const allMessages: SolcMessage[] = Array.isArray(output.errors) ? output.errors : []
  const errors = allMessages
    .filter((m) => m.severity === 'error')
    .map((m) => m.formattedMessage ?? m.message ?? 'Compilation error')
  const warnings = allMessages
    .filter((m) => m.severity !== 'error')
    .map((m) => m.formattedMessage ?? m.message ?? 'Compilation warning')

  const sourceAst = output.sources?.[fileName]?.ast ?? null

  let bytecodeSize: number | null = null
  const bytecode = contractName ? output.contracts?.[fileName]?.[contractName]?.evm?.bytecode?.object : undefined
  if (bytecode) {
    bytecodeSize = Math.floor(bytecode.length / 2)
  }

  return NextResponse.json({
    success: errors.length === 0,
    contractName,
    errors,
    warnings,
    ast: sourceAst,
    bytecodeSize,
  })
}
