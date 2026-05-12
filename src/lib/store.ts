import { create } from 'zustand'
import { devtools, persist } from 'zustand/middleware'

const backendBaseUrl = process.env.NEXT_PUBLIC_BACKEND_URL || 'http://localhost:8001'

type AnalysisInput = {
  sourceCode: string
  ast: unknown
  bytecodeSize?: number | null
  compilationErrors?: string[]
  compilationWarnings?: string[]
}

type AnalysisOutput = {
  complexityScore: number
  complexity: {
    functions: number
    branches: number
    lines: number
    cyclomatic: number
  }
  securityScore: number
  gasEstimate: number
  findings: VerificationResult[]
}

const analyzeSolidity = (input: AnalysisInput): AnalysisOutput => {
  const source = input.sourceCode || ''
  const lines = source.split(/\r?\n/).length
  const findings: VerificationResult[] = []
  const compilationErrors = input.compilationErrors ?? []
  const compilationWarnings = input.compilationWarnings ?? []

  for (const err of compilationErrors) {
    findings.push({ type: 'logic', severity: 'critical', message: err })
  }

  for (const warn of compilationWarnings) {
    findings.push({ type: 'best-practice', severity: 'medium', message: warn })
  }

  let functionCount = 0
  let branchCount = 0
  let externalCallCount = 0
  let delegateCallCount = 0
  let selfDestructCount = 0
  let txOriginCount = 0
  let inlineAssemblyCount = 0

  const visited = new WeakSet<object>()
  const visit = (node: unknown) => {
    if (!node || typeof node !== 'object') return
    const obj = node as Record<string, unknown>
    if (visited.has(obj)) return
    visited.add(obj)

    const nodeType = typeof obj.nodeType === 'string' ? obj.nodeType : ''
    if (nodeType === 'FunctionDefinition') {
      functionCount += 1
    }
    if (
      nodeType === 'IfStatement' ||
      nodeType === 'ForStatement' ||
      nodeType === 'WhileStatement' ||
      nodeType === 'DoWhileStatement' ||
      nodeType === 'Conditional' ||
      nodeType === 'TryStatement' ||
      nodeType === 'CatchClause'
    ) {
      branchCount += 1
    }
    if (nodeType === 'InlineAssembly') {
      inlineAssemblyCount += 1
    }
    if (nodeType === 'FunctionCall') {
      const expression = obj.expression as Record<string, unknown> | undefined
      if (expression?.nodeType === 'MemberAccess') {
        const memberName = String(expression.memberName || '')
        if (memberName === 'call' || memberName === 'send' || memberName === 'transfer') {
          externalCallCount += 1
        }
        if (memberName === 'delegatecall') {
          delegateCallCount += 1
        }
      }
      if (expression?.nodeType === 'Identifier' && String(expression.name || '') === 'selfdestruct') {
        selfDestructCount += 1
      }
    }
    if (nodeType === 'MemberAccess') {
      const expression = obj.expression as Record<string, unknown> | undefined
      const memberName = String(obj.memberName || '')
      if (expression?.nodeType === 'Identifier' && String(expression.name || '') === 'tx' && memberName === 'origin') {
        txOriginCount += 1
      }
    }

    for (const value of Object.values(obj)) {
      if (Array.isArray(value)) {
        value.forEach(visit)
      } else if (value && typeof value === 'object') {
        visit(value)
      }
    }
  }

  visit(input.ast)

  if (delegateCallCount > 0) {
    findings.push({
      type: 'security',
      severity: 'high',
      message: `delegatecall usage detected (${delegateCallCount})`,
      suggestion: 'Review delegatecall usage and restrict targets.',
    })
  }
  if (txOriginCount > 0) {
    findings.push({
      type: 'security',
      severity: 'high',
      message: `tx.origin usage detected (${txOriginCount})`,
      suggestion: 'Use msg.sender instead of tx.origin.',
    })
  }
  if (selfDestructCount > 0) {
    findings.push({
      type: 'security',
      severity: 'medium',
      message: `selfdestruct usage detected (${selfDestructCount})`,
      suggestion: 'Avoid selfdestruct unless strictly necessary.',
    })
  }
  if (inlineAssemblyCount > 0) {
    findings.push({
      type: 'security',
      severity: 'medium',
      message: `inline assembly detected (${inlineAssemblyCount})`,
      suggestion: 'Limit inline assembly to audited sections.',
    })
  }
  if (externalCallCount > 0) {
    findings.push({
      type: 'security',
      severity: 'low',
      message: `external value transfer calls detected (${externalCallCount})`,
      suggestion: 'Confirm reentrancy protections around external calls.',
    })
  }

  const cyclomatic = 1 + functionCount + branchCount
  const density = cyclomatic / Math.max(1, lines)
  const complexityScore = Math.min(100, Math.round(density * 400))

  const severityWeight: Record<VerificationResult['severity'], number> = {
    low: 3,
    medium: 8,
    high: 15,
    critical: 25,
  }
  const totalPenalty = findings.reduce((sum, item) => sum + severityWeight[item.severity], 0)
  const securityScore = Math.max(0, 100 - totalPenalty)

  const bytecodeSize = input.bytecodeSize ?? null
  const gasEstimate = bytecodeSize ? Math.round(200000 + bytecodeSize * 200) : 0

  return {
    complexityScore,
    complexity: {
      functions: functionCount,
      branches: branchCount,
      lines,
      cyclomatic,
    },
    securityScore,
    gasEstimate,
    findings,
  }
}

// Types for the smart contract automation system
export interface DSLContract {
  id: string
  name: string
  content: string
  type: 'purchase' | 'employment' | 'loan' | 'consulting' | 'custom'
  createdAt: Date
  updatedAt: Date
  isValid: boolean
  validationErrors: string[]
}

export interface SolidityContract {
  id: string
  dslContractId: string
  code: string
  compilationStatus: 'pending' | 'success' | 'error'
  compilationErrors: string[]
  compilationWarnings?: string[]
  gasEstimate?: number
  bytecodeSize?: number
  compilerAst?: unknown
  securityScore?: number
  verificationStatus: 'pending' | 'verified' | 'failed'
  verificationResults: VerificationResult[]
  translationWarnings?: string[]
  translationTimeMs?: number
  dslAst?: unknown
  solidityAst?: unknown
  analysis?: {
    complexityScore: number
    complexity: {
      functions: number
      branches: number
      lines: number
      cyclomatic: number
    }
    securityScore: number
    gasEstimate: number
    findings: VerificationResult[]
  }
}

export interface VerificationResult {
  type: 'security' | 'logic' | 'gas' | 'best-practice'
  severity: 'low' | 'medium' | 'high' | 'critical'
  message: string
  line?: number
  suggestion?: string
}

export interface GenerateFromUrlResult {
  dslText: string
  contractType: string
  requiredFields: string[]
  missingFields: string[]
  extractedTerms: Record<string, string>
}

// Main application state interface
interface AppState {
  // UI State
  activeTab: 'editor' | 'generator' | 'verification'
  sidebarOpen: boolean
  theme: 'dark' | 'light'
  
  // Translation State (Java-based, deterministic)
  translationInProgress: boolean
  
  // DSL Editor State
  currentDSL: string
  dslContracts: DSLContract[]
  activeDSLContract: string | null
  
  // Solidity Generator State
  currentSolidity: string
  solidityContracts: SolidityContract[]
  activeSolidityContract: string | null
  
  // Verification State
  verificationResults: VerificationResult[]
  isVerifying: boolean
  
  // Performance State
  compilationTime: number
  verificationTime: number
  
  // Actions
  setActiveTab: (tab: 'editor' | 'generator' | 'verification') => void
  setSidebarOpen: (open: boolean) => void
  setTheme: (theme: 'dark' | 'light') => void
  
  // Translation Actions
  setTranslationInProgress: (inProgress: boolean) => void
  
  // DSL Actions
  setCurrentDSL: (dsl: string) => void
  createDSLContract: (contract: Omit<DSLContract, 'id' | 'createdAt' | 'updatedAt'>) => void
  updateDSLContract: (id: string, updates: Partial<DSLContract>) => void
  deleteDSLContract: (id: string) => void
  setActiveDSLContract: (id: string | null) => void
  validateDSL: (dsl: string) => Promise<{ isValid: boolean; errors: string[] }>
  
  // Solidity Actions
  setCurrentSolidity: (solidity: string) => void
  generateSolidity: (dslContractId: string) => Promise<void>
  generateFromUrl: (
    url: string,
    userAgent?: string,
    options?: { contractType?: string; overrides?: Record<string, string> }
  ) => Promise<GenerateFromUrlResult>
  compileSolidity: (solidityContractId: string) => Promise<void>
  setActiveSolidityContract: (id: string | null) => void
  
  // Verification Actions
  verifyContract: (solidityContractId: string) => Promise<void>
  setVerificationResults: (results: VerificationResult[]) => void
}

// Create the store with persistence and devtools
export const useAppStore = create<AppState>()(
  devtools(
    persist(
      (set, get) => ({
        // Initial UI State
        activeTab: 'editor',
        sidebarOpen: true,
        theme: 'dark',
        
        // Initial Translation State
        translationInProgress: false,
        
        // Initial DSL State
        currentDSL: '',
        dslContracts: [],
        activeDSLContract: null,
        
        // Initial Solidity State
        currentSolidity: '',
        solidityContracts: [],
        activeSolidityContract: null,
        
        // Initial Verification State
        verificationResults: [],
        isVerifying: false,
        
        // Initial Performance State
        compilationTime: 0,
        verificationTime: 0,
        
        // UI Actions
        setActiveTab: (tab) => set({ activeTab: tab }),
        setSidebarOpen: (open) => set({ sidebarOpen: open }),
        setTheme: (theme) => set({ theme }),
        
        // Translation Actions
        setTranslationInProgress: (inProgress) => set({ translationInProgress: inProgress }),
        
        // DSL Actions
        setCurrentDSL: (dsl) => set({ currentDSL: dsl }),
        
        createDSLContract: (contract) => {
          const newContract: DSLContract = {
            ...contract,
            id: crypto.randomUUID(),
            createdAt: new Date(),
            updatedAt: new Date(),
          }
          set((state) => ({
            dslContracts: [...state.dslContracts, newContract],
            activeDSLContract: newContract.id,
          }))
        },
        
        updateDSLContract: (id, updates) => {
          set((state) => ({
            dslContracts: state.dslContracts.map((contract) =>
              contract.id === id
                ? { ...contract, ...updates, updatedAt: new Date() }
                : contract
            ),
          }))
        },
        
        deleteDSLContract: (id) => {
          set((state) => ({
            dslContracts: state.dslContracts.filter((contract) => contract.id !== id),
            activeDSLContract: state.activeDSLContract === id ? null : state.activeDSLContract,
          }))
        },
        
        setActiveDSLContract: (id) => set({ activeDSLContract: id }),
        
        validateDSL: async (dslText: string) => {
          try {
          const response = await fetch(`${backendBaseUrl}/api/contracts/validate`, {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ dslText })
            })
            
            const result = await response.json()
            
            return {
              isValid: result.success,
              errors: result.errors || []
            }
          } catch {
            return {
              isValid: false,
              errors: ['Validation service unavailable']
            }
          }
        },
        
        // Solidity Actions
        setCurrentSolidity: (solidity) => set({ currentSolidity: solidity }),
        
        generateSolidity: async (dslContractId) => {
          const dslContract = get().dslContracts.find((c) => c.id === dslContractId)
          if (!dslContract) return
          
          try {
          const response = await fetch(`${backendBaseUrl}/api/contracts/translate`, {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ dslText: dslContract.content })
            })
            
            const result = await response.json()
            
            if (result.success) {
              const newSolidityContract: SolidityContract = {
                id: crypto.randomUUID(),
                dslContractId,
                code: result.solidity_code,
                compilationStatus: 'pending',
                compilationErrors: [],
                gasEstimate: result.estimated_gas || 0,
                translationWarnings: result.warnings || [],
                translationTimeMs: result.translation_time_ms || 0,
                dslAst: result.ast,
                solidityAst: result.solidity_ast,
                verificationStatus: 'pending',
                verificationResults: [],
              }
              
              set((state) => ({
                solidityContracts: [...state.solidityContracts, newSolidityContract],
                activeSolidityContract: newSolidityContract.id,
                currentSolidity: result.solidity_code,
              }))
            } else {
              throw new Error(result.errors?.join(', ') || 'Translation failed')
            }
          } catch (error) {
            console.error('Solidity generation failed:', error)
            throw error
          }
        },

        generateFromUrl: async (url: string, userAgent?: string, options?: { contractType?: string; overrides?: Record<string, string> }) => {
          const trimmedUrl = url.trim()
          if (!trimmedUrl) {
            return {
              dslText: '',
              contractType: 'general',
              requiredFields: [],
              missingFields: [],
              extractedTerms: {},
            }
          }

          const response = await fetch(`${backendBaseUrl}/api/contracts/translate-url`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              url: trimmedUrl,
              userAgent: userAgent?.trim() || undefined,
              contractType: options?.contractType,
              overrides: options?.overrides,
            }),
          })

          const json = (await response.json()) as unknown
          if (!json || typeof json !== 'object') {
            throw new Error('Unexpected response')
          }

          const record = json as Record<string, unknown>
          if (typeof record.error === 'string' && record.error.trim()) {
            throw new Error(record.error)
          }
          const dslText = typeof record.dsl_text === 'string' ? record.dsl_text : ''
          const contractType = typeof record.contract_type === 'string' ? record.contract_type : 'general'
          const requiredFields = Array.isArray(record.required_fields) ? (record.required_fields as string[]) : []
          const missingFields = Array.isArray(record.missing_fields) ? (record.missing_fields as string[]) : []
          const extractedTerms =
            record.extracted_terms && typeof record.extracted_terms === 'object'
              ? (record.extracted_terms as Record<string, string>)
              : {}
          const translation =
            record.translation && typeof record.translation === 'object'
              ? (record.translation as Record<string, unknown>)
              : null

          if (!dslText) {
            throw new Error('No DSL generated')
          }
          if (!translation) {
            set({ currentDSL: dslText })
            return {
              dslText,
              contractType,
              requiredFields,
              missingFields,
              extractedTerms,
            }
          }

          const translationSuccess = Boolean(translation.success)
          const solidityCode = typeof translation.solidity_code === 'string' ? translation.solidity_code : ''
          const contractName = typeof translation.contract_name === 'string' ? translation.contract_name : 'ImportedContract'
          const errors = Array.isArray(translation.errors) ? (translation.errors as string[]) : []
          const warnings = Array.isArray(translation.warnings) ? (translation.warnings as string[]) : []
          const translationTimeMs = typeof translation.translation_time_ms === 'number' ? translation.translation_time_ms : 0
          const estimatedGas = typeof translation.estimated_gas === 'number' ? translation.estimated_gas : 0

          const dslId = crypto.randomUUID()
          const solidityId = crypto.randomUUID()

          const newDslContract: DSLContract = {
            id: dslId,
            name: contractName,
            content: dslText,
            type: 'custom',
            createdAt: new Date(),
            updatedAt: new Date(),
            isValid: translationSuccess,
            validationErrors: errors,
          }

          const newSolidityContract: SolidityContract = {
            id: solidityId,
            dslContractId: dslId,
            code: solidityCode,
            compilationStatus: 'pending',
            compilationErrors: [],
            gasEstimate: estimatedGas,
            translationWarnings: warnings,
            translationTimeMs,
            dslAst: translation.ast,
            solidityAst: translation.solidity_ast,
            verificationStatus: 'pending',
            verificationResults: [],
          }

          if (!response.ok || !translationSuccess) {
            set((state) => ({
              dslContracts: [...state.dslContracts, newDslContract],
              activeDSLContract: dslId,
              currentDSL: dslText,
            }))
            throw new Error(errors.length ? errors.join(', ') : 'Translation failed')
          }

          set((state) => ({
            dslContracts: [...state.dslContracts, newDslContract],
            activeDSLContract: dslId,
            currentDSL: dslText,
            solidityContracts: [...state.solidityContracts, newSolidityContract],
            activeSolidityContract: solidityId,
            currentSolidity: solidityCode,
          }))

          return {
            dslText,
            contractType,
            requiredFields,
            missingFields,
            extractedTerms,
          }
        },
        
        compileSolidity: async (solidityContractId) => {
          const contract = get().solidityContracts.find((c) => c.id === solidityContractId)
          if (!contract) return

          const start = Date.now()
          let result:
            | {
                success: boolean
                errors: string[]
                warnings: string[]
                ast: unknown
                bytecodeSize: number | null
              }
            | null = null

          try {
            const response = await fetch('/api/solidity/compile', {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ sourceCode: contract.code }),
            })

            const json = (await response.json()) as unknown
            if (json && typeof json === 'object') {
              const record = json as Record<string, unknown>
              result = {
                success: Boolean(record.success),
                errors: Array.isArray(record.errors) ? (record.errors as string[]) : [],
                warnings: Array.isArray(record.warnings) ? (record.warnings as string[]) : [],
                ast: record.ast,
                bytecodeSize: typeof record.bytecodeSize === 'number' ? record.bytecodeSize : null,
              }
            }

            if (!response.ok) {
              result = {
                success: false,
                errors: result?.errors?.length ? result.errors : [`Compilation failed (HTTP ${response.status})`],
                warnings: result?.warnings ?? [],
                ast: result?.ast,
                bytecodeSize: null,
              }
            }
          } catch {
            result = {
              success: false,
              errors: ['Compilation service unavailable'],
              warnings: [],
              ast: null,
              bytecodeSize: null,
            }
          }

          if (!result) {
            result = {
              success: false,
              errors: ['Compilation failed'],
              warnings: [],
              ast: null,
              bytecodeSize: null,
            }
          }

          set((state) => ({
            compilationTime: Date.now() - start,
            solidityContracts: state.solidityContracts.map((c) => {
              if (c.id !== solidityContractId) return c
              const analysis = analyzeSolidity({
                sourceCode: c.code,
                ast: result.ast,
                bytecodeSize: result.bytecodeSize ?? undefined,
                compilationErrors: result.errors,
                compilationWarnings: result.warnings,
              })
              return {
                ...c,
                compilationStatus: result.success ? 'success' : 'error',
                compilationErrors: result.errors,
                compilationWarnings: result.warnings,
                compilerAst: result.ast,
                bytecodeSize: result.bytecodeSize ?? undefined,
                analysis,
                gasEstimate: analysis.gasEstimate,
              }
            }),
          }))
        },
        
        setActiveSolidityContract: (id) => set({ activeSolidityContract: id }),
        
        // Verification Actions
        verifyContract: async (solidityContractId) => {
          set({ isVerifying: true })
          const startTime = Date.now()
          try {
            const contract = get().solidityContracts.find((c) => c.id === solidityContractId)
            if (!contract) {
              set({ verificationResults: [] })
              return
            }

            if (contract.compilationStatus === 'pending') {
              await get().compileSolidity(solidityContractId)
            }

            const updated = get().solidityContracts.find((c) => c.id === solidityContractId)
            const compilationErrors = updated?.compilationErrors ?? []
            const compilationWarnings = updated?.compilationWarnings ?? []
            const translationWarnings = updated?.translationWarnings ?? []

            const analysis = updated?.analysis ?? analyzeSolidity({
              sourceCode: updated?.code || '',
              ast: updated?.compilerAst ?? null,
              bytecodeSize: updated?.bytecodeSize ?? undefined,
              compilationErrors,
              compilationWarnings,
            })

            const results: VerificationResult[] = [...analysis.findings]
            for (const warn of translationWarnings) {
              results.push({ type: 'best-practice', severity: 'low', message: warn })
            }

            const severityRank: Record<VerificationResult['severity'], number> = {
              low: 1,
              medium: 2,
              high: 3,
              critical: 4,
            }
            const hasBlocking = results.some((item) => severityRank[item.severity] >= 3)
            const securityScore = Math.max(0, analysis.securityScore - translationWarnings.length * 2)
            const verificationStatus: SolidityContract['verificationStatus'] = hasBlocking ? 'failed' : 'verified'

            set((state) => ({
              solidityContracts: state.solidityContracts.map((c) =>
                c.id === solidityContractId
                  ? {
                      ...c,
                      verificationStatus,
                      verificationResults: results,
                      securityScore,
                      analysis: {
                        ...analysis,
                        securityScore,
                        findings: results,
                      },
                    }
                  : c
              ),
              verificationResults: results,
            }))
          } catch {
            set({
              verificationResults: [
                {
                  type: 'logic',
                  severity: 'critical',
                  message: 'Analysis failed',
                },
              ],
            })
          } finally {
            set({ isVerifying: false, verificationTime: Date.now() - startTime })
          }
        },
        
        setVerificationResults: (results) => set({ verificationResults: results }),
      }),
      {
        name: 'smart-contract-automation-store',
        partialize: (state) => ({
          theme: state.theme,
          sidebarOpen: state.sidebarOpen,
          dslContracts: state.dslContracts,
          solidityContracts: state.solidityContracts,
        }),
      }
    ),
    { name: 'SmartContractAutomationStore' }
  )
)

// Selector hooks for optimized re-renders
export const useActiveTab = () => useAppStore((state) => state.activeTab)
export const useSidebarOpen = () => useAppStore((state) => state.sidebarOpen)
export const useTheme = () => useAppStore((state) => state.theme)
export const useCurrentDSL = () => useAppStore((state) => state.currentDSL)
export const useCurrentSolidity = () => useAppStore((state) => state.currentSolidity)
export const useVerificationResults = () => useAppStore((state) => state.verificationResults)
export const useIsVerifying = () => useAppStore((state) => state.isVerifying)
