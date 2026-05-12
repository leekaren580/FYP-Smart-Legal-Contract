'use client'

import { useId, useRef, useState } from 'react'
import { motion } from 'framer-motion'
import Editor, { type OnMount } from '@monaco-editor/react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Separator } from '@/components/ui/separator'
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog'
import { 
  Play, 
  Save, 
  FileText, 
  CheckCircle, 
  AlertCircle, 
  Zap,
  Clock,
  Code,
  Sparkles,
  Link2
} from 'lucide-react'
import { useAppStore } from '@/lib/store'
import { toast } from 'sonner'

export function DSLEditor() {
  const {
    currentDSL,
    setCurrentDSL,
    validateDSL,
    generateSolidity,
    generateFromUrl,
    activeDSLContract,
    dslContracts,
    createDSLContract,
    updateDSLContract,
    setActiveTab
  } = useAppStore()

  const [isValidating, setIsValidating] = useState(false)
  const [validationResults, setValidationResults] = useState<{
    isValid: boolean
    errors: string[]
  } | null>(null)
  const [isGenerating, setIsGenerating] = useState(false)
  type MonacoEditor = Parameters<OnMount>[0]
  const editorRef = useRef<MonacoEditor | null>(null)

  const [sampleNames, setSampleNames] = useState<string[]>([])
  const [isLoadingSamples, setIsLoadingSamples] = useState(false)
  const [remoteUrl, setRemoteUrl] = useState('')
  const [remoteUserAgent, setRemoteUserAgent] = useState('')
  const [isGeneratingFromUrl, setIsGeneratingFromUrl] = useState(false)
  const [sourceType, setSourceType] = useState<'loan' | 'consulting'>('loan')
  const [sourceUrls, setSourceUrls] = useState<string[]>([])
  const [isLoadingSources, setIsLoadingSources] = useState(false)
  const [missingFields, setMissingFields] = useState<string[]>([])
  const [requiredFields, setRequiredFields] = useState<string[]>([])
  const [extractedTerms, setExtractedTerms] = useState<Record<string, string>>({})
  const [missingValues, setMissingValues] = useState<Record<string, string>>({})
  const [isMissingDialogOpen, setIsMissingDialogOpen] = useState(false)
  const [isAddressDialogOpen, setIsAddressDialogOpen] = useState(false)
  const [addressRoles, setAddressRoles] = useState<string[]>([])
  const [addressValues, setAddressValues] = useState<Record<string, string>>({})
  const remoteUrlInputRef = useRef<HTMLInputElement | null>(null)
  const uploadInputId = `dsl-upload-${useId()}`
  const defaultUserAgent =
    'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36 (contact: dev@example.com)'
  const backendBaseUrl = process.env.NEXT_PUBLIC_BACKEND_URL || 'http://localhost:8001'

  const placeholderAddresses = new Set([
    '0x0000000000000000000000000000000000000001',
    '0x0000000000000000000000000000000000000002',
    '0x0000000000000000000000000000000000000003',
    '0x0000000000000000000000000000000000000004',
  ])
  const addressPattern = /^0x[a-fA-F0-9]{40}$/

  const sampleAddresses: Record<string, string> = {
    lender: '0x1111111111111111111111111111111111111111',
    borrower: '0x2222222222222222222222222222222222222222',
    consultant: '0x3333333333333333333333333333333333333333',
    client: '0x4444444444444444444444444444444444444444',
  }

  const detectPlaceholderRoles = (dslText: string) => {
    const match = dslText.match(/parties\s*\{([\s\S]*?)\}/i)
    if (!match) return []
    const block = match[1]
    const roles: string[] = []
    const regex = /(\w+)\s*:\s*"(0x[a-fA-F0-9]{40})"/g
    let result: RegExpExecArray | null
    while ((result = regex.exec(block)) !== null) {
      const role = result[1]
      const address = result[2].toLowerCase()
      if (placeholderAddresses.has(address)) {
        roles.push(role)
      }
    }
    return roles
  }

  const openAddressDialogIfNeeded = (dslText: string, terms: Record<string, string>) => {
    const roles = detectPlaceholderRoles(dslText)
    if (roles.length === 0) return
    const nextValues = roles.reduce((acc, role) => {
      acc[role] = addressValues[role] || sampleAddresses[role] || ''
      return acc
    }, {} as Record<string, string>)
    setAddressRoles(roles)
    setAddressValues(nextValues)
    setIsAddressDialogOpen(true)
    if (Object.keys(terms).length > 0) {
      toast.message('Replace placeholder addresses', {
        description: 'We detected placeholder addresses. Add real addresses to make the contract deployment-ready.',
      })
    }
  }

  const resolveUserAgent = (url: string) => {
    const trimmed = remoteUserAgent.trim()
    if (trimmed) return trimmed
    return url.includes('sec.gov') ? defaultUserAgent : undefined
  }

  const loadSampleList = async () => {
    setIsLoadingSamples(true)
    try {
      const response = await fetch(`${backendBaseUrl}/api/contracts/samples`)
      const result = (await response.json()) as { samples?: string[] }
      setSampleNames(Array.isArray(result.samples) ? result.samples : [])
    } catch {
      setSampleNames([])
    } finally {
      setIsLoadingSamples(false)
    }
  }

  const handleLoadSample = async (name: string) => {
    try {
      const response = await fetch(`${backendBaseUrl}/api/contracts/samples/${encodeURIComponent(name)}`)
      const result = (await response.json()) as { content?: string; error?: string }
      if (!response.ok) {
        toast.error('Failed to load sample', { description: result.error || 'Unknown error' })
        return
      }
      setCurrentDSL(result.content || '')
      setValidationResults(null)
      toast.success('Sample loaded', { description: name })
    } catch {
      toast.error('Failed to load sample', { description: 'Backend unavailable' })
    }
  }

  const handleUploadFile = async (file: File | null) => {
    if (!file) return
    try {
      const text = await file.text()
      setCurrentDSL(text)
      setValidationResults(null)
      toast.success('File loaded', { description: file.name })
    } catch {
      toast.error('Upload failed', { description: 'Could not read file' })
    }
  }

  const loadSources = async () => {
    setIsLoadingSources(true)
    try {
      const response = await fetch(`${backendBaseUrl}/api/contracts/sources?type=${encodeURIComponent(sourceType)}`)
      const result = (await response.json()) as { sources?: string[] }
      setSourceUrls(Array.isArray(result.sources) ? result.sources : [])
    } catch {
      setSourceUrls([])
    } finally {
      setIsLoadingSources(false)
    }
  }

  const handleGenerateContractFromUrl = async (overrides?: Record<string, string>, urlOverride?: string) => {
    const url = (urlOverride ?? remoteUrl).trim()
    if (!url) {
      toast.error('URL required', { description: 'Paste a URL to generate a contract.' })
      return
    }

    setIsGeneratingFromUrl(true)
    try {
      if (urlOverride) {
        setRemoteUrl(url)
      }
      const userAgent = resolveUserAgent(url)
      if (!remoteUserAgent.trim() && userAgent) {
        setRemoteUserAgent(userAgent)
      }
      const result = await generateFromUrl(url, userAgent, {
        contractType: sourceType,
        overrides,
      })
      setRequiredFields(result.requiredFields)
      setMissingFields(result.missingFields)
      setExtractedTerms(result.extractedTerms)
      if (result.missingFields.length > 0) {
        const initialValues = result.missingFields.reduce((acc, field) => {
          if (overrides?.[field]) {
            acc[field] = overrides[field]
            return acc
          }
          if (sampleAddresses[field]) {
            acc[field] = sampleAddresses[field]
            return acc
          }
          acc[field] = result.extractedTerms[field] ?? ''
          return acc
        }, {} as Record<string, string>)
        setMissingValues(initialValues)
        setIsMissingDialogOpen(true)
        toast.error('Missing information', { description: 'Fill in the required fields to continue.' })
        return
      }
      setMissingFields([])
      setIsMissingDialogOpen(false)
      toast.success('Smart contract generated', { description: 'Solidity code is ready.' })
      setActiveTab('generator')
      openAddressDialogIfNeeded(result.dslText ?? currentDSL, result.extractedTerms)
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Generation failed'
      toast.error('Generation failed', { description: message })
    } finally {
      setIsGeneratingFromUrl(false)
    }
  }

  const handleMissingInfoSubmit = async () => {
    await handleGenerateContractFromUrl(missingValues)
  }

  const handleAddressSubmit = async () => {
    const cleaned = Object.entries(addressValues).reduce((acc, [key, value]) => {
      const trimmed = value.trim()
      if (trimmed) {
        acc[key] = trimmed
      }
      return acc
    }, {} as Record<string, string>)
    if (Object.keys(cleaned).length === 0) {
      setIsAddressDialogOpen(false)
      return
    }
    await handleGenerateContractFromUrl(cleaned)
    setIsAddressDialogOpen(false)
  }

  const missingIncomplete = missingFields.some((field) => {
    const value = missingValues[field]?.trim() || ''
    if (sampleAddresses[field]) {
      return !addressPattern.test(value)
    }
    return value.length === 0
  })
  const addressIncomplete = addressRoles.some((role) => {
    const value = addressValues[role]?.trim() || ''
    return !addressPattern.test(value)
  })
  const formatFieldLabel = (field: string) =>
    field
      .replace(/_/g, ' ')
      .replace(/\b\w/g, (char) => char.toUpperCase())

  const handleEditorDidMount: OnMount = (editor, monaco) => {
    editorRef.current = editor

    // Define custom DSL language
    monaco.languages.register({ id: 'dsl' })

    // Define syntax highlighting rules
    monaco.languages.setMonarchTokensProvider('dsl', {
      tokenizer: {
        root: [
          [/\b(contract|parties|terms|conditions|penalties|dispute_resolution)\b/, 'keyword'],
          [/\b(buyer|seller|arbitrator|item|price|delivery_date|payment_deadline)\b/, 'variable'],
          [/\b(true|false)\b/, 'boolean'],
          [/\b\d+(\.\d+)?\s*(ETH|days|hours)\b/, 'number'],
          [/0x[a-fA-F0-9]+/, 'string'],
          [/".*?"/, 'string'],
          [/\d{4}-\d{2}-\d{2}/, 'date'],
          [/{|}/, 'bracket'],
          [/:/, 'delimiter'],
        ],
      },
    })

    // Define theme
    monaco.editor.defineTheme('dsl-dark', {
      base: 'vs-dark',
      inherit: true,
      rules: [
        { token: 'keyword', foreground: '569cd6', fontStyle: 'bold' },
        { token: 'variable', foreground: '9cdcfe' },
        { token: 'boolean', foreground: '569cd6' },
        { token: 'number', foreground: 'b5cea8' },
        { token: 'string', foreground: 'ce9178' },
        { token: 'date', foreground: 'd7ba7d' },
        { token: 'bracket', foreground: 'ffd700' },
        { token: 'delimiter', foreground: 'd4d4d4' },
      ],
      colors: {
        'editor.background': '#0c0c0c',
        'editor.foreground': '#f8f8f2',
        'editorLineNumber.foreground': '#6e7681',
        'editor.selectionBackground': '#264f78',
        'editor.lineHighlightBackground': '#1a1a1a',
      },
    })

    monaco.editor.setTheme('dsl-dark')

    // Add auto-completion
    monaco.languages.registerCompletionItemProvider('dsl', {
      provideCompletionItems: (model, position) => {
        const word = model.getWordUntilPosition(position)
        const range = {
          startLineNumber: position.lineNumber,
          endLineNumber: position.lineNumber,
          startColumn: word.startColumn,
          endColumn: word.endColumn,
        }

        return {
          suggestions: [
            {
              label: 'contract',
              kind: monaco.languages.CompletionItemKind.Keyword,
              insertText: 'contract ${1:ContractName} {\n\t$0\n}',
              insertTextRules: monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet,
              range,
            },
            {
              label: 'parties',
              kind: monaco.languages.CompletionItemKind.Keyword,
              insertText: 'parties {\n\tbuyer: "${1:0x...}"\n\tseller: "${2:0x...}"\n}',
              insertTextRules: monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet,
              range,
            },
            {
              label: 'terms',
              kind: monaco.languages.CompletionItemKind.Keyword,
              insertText: 'terms {\n\titem: "${1:description}"\n\tprice: "${2:amount} ETH"\n}',
              insertTextRules: monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet,
              range,
            },
          ],
        }
      },
    })
  }

  const handleValidate = async () => {
    setIsValidating(true)
    try {
      const results = await validateDSL(currentDSL)
      setValidationResults(results)
      
      if (results.isValid) {
        toast.success('DSL validation passed!', {
          description: 'Your contract definition is syntactically correct.',
        })
      } else {
        toast.error('DSL validation failed', {
          description: `Found ${results.errors.length} error(s) in your contract.`,
        })
      }
    } catch {
      toast.error('Validation error', {
        description: 'An unexpected error occurred during validation.',
      })
    } finally {
      setIsValidating(false)
    }
  }

  const handleGenerate = async () => {
    if (!validationResults?.isValid) {
      toast.error('Please validate DSL first', {
        description: 'Fix all validation errors before generating Solidity code.',
      })
      return
    }

    setIsGenerating(true)
    try {
      // Create or update DSL contract
      let contractId = activeDSLContract
      if (!contractId) {
        const newContract = {
          name: 'New Contract',
          content: currentDSL,
          type: 'purchase' as const,
          isValid: true,
          validationErrors: [],
        }
        createDSLContract(newContract)
        contractId = dslContracts[dslContracts.length - 1]?.id || crypto.randomUUID()
      } else {
        updateDSLContract(contractId, {
          content: currentDSL,
          isValid: true,
          validationErrors: [],
        })
      }

      await generateSolidity(contractId)
      
      toast.success('Solidity code generated!', {
        description: 'Your smart contract has been successfully generated.',
        action: {
          label: 'View Code',
          onClick: () => setActiveTab('generator'),
        },
      })
    } catch {
      toast.error('Generation failed', {
        description: 'An error occurred while generating Solidity code.',
      })
    } finally {
      setIsGenerating(false)
    }
  }

  const handleSave = () => {
    if (activeDSLContract) {
      updateDSLContract(activeDSLContract, {
        content: currentDSL,
        updatedAt: new Date(),
      })
    } else {
      createDSLContract({
        name: 'Untitled Contract',
        content: currentDSL,
        type: 'purchase',
        isValid: validationResults?.isValid || false,
        validationErrors: validationResults?.errors || [],
      })
    }
    
    toast.success('Contract saved!', {
      description: 'Your DSL contract has been saved successfully.',
    })
  }

  return (
    <div className="flex flex-col h-full gap-6">
      {/* Header */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.3 }}
      >
        <Card className="glass">
          <CardHeader className="pb-3">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="h-10 w-10 rounded-lg bg-gradient-to-br from-primary to-blockchain flex items-center justify-center">
                  <FileText className="h-5 w-5 text-primary-foreground" />
                </div>
                <div>
                  <CardTitle className="text-xl">DSL Contract Editor</CardTitle>
                  <p className="text-sm text-muted-foreground">
                    Define your contract using our Domain-Specific Language
                  </p>
                </div>
              </div>
              
              <div className="flex items-center gap-2">
                <Badge variant="outline" className="gap-1">
                  <Code className="h-3 w-3" />
                  DSL v2.0
                </Badge>
                {validationResults && (
                  <Badge 
                    variant={validationResults.isValid ? "default" : "destructive"}
                    className="gap-1"
                  >
                    {validationResults.isValid ? (
                      <CheckCircle className="h-3 w-3" />
                    ) : (
                      <AlertCircle className="h-3 w-3" />
                    )}
                    {validationResults.isValid ? 'Valid' : 'Invalid'}
                  </Badge>
                )}
              </div>
            </div>
          </CardHeader>
        </Card>
      </motion.div>

      {/* Editor and Sidebar */}
      <div className="flex-1 grid grid-cols-1 lg:grid-cols-4 gap-6">
        {/* Main Editor */}
        <motion.div
          className="lg:col-span-3"
          initial={{ opacity: 0, x: -20 }}
          animate={{ opacity: 1, x: 0 }}
          transition={{ duration: 0.3, delay: 0.1 }}
        >
          <Card className="h-full">
            <CardHeader className="pb-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Sparkles className="h-4 w-4 text-primary" />
                  <span className="font-medium">Smart Editor</span>
                </div>
                
                <div className="flex items-center gap-2">
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={handleValidate}
                    disabled={isValidating}
                    className="gap-2"
                  >
                    {isValidating ? (
                      <Clock className="h-4 w-4 animate-spin" />
                    ) : (
                      <CheckCircle className="h-4 w-4" />
                    )}
                    Validate
                  </Button>
                  
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={handleSave}
                    className="gap-2"
                  >
                    <Save className="h-4 w-4" />
                    Save
                  </Button>
                  
                  <Button
                    onClick={handleGenerate}
                    disabled={isGenerating || !validationResults?.isValid}
                    className="gap-2 animate-pulse-glow"
                    size="sm"
                  >
                    {isGenerating ? (
                      <Clock className="h-4 w-4 animate-spin" />
                    ) : (
                      <Play className="h-4 w-4" />
                    )}
                    Generate
                  </Button>
                </div>
              </div>
              

            </CardHeader>
            
            <CardContent className="p-0">
              <div className="h-[600px] rounded-b-lg overflow-hidden">
                <Editor
                  height="100%"
                  language="dsl"
                  value={currentDSL}
                  onChange={(value) => setCurrentDSL(value || '')}
                  onMount={handleEditorDidMount}
                  options={{
                    minimap: { enabled: true },
                    fontSize: 14,
                    lineNumbers: 'on',
                    roundedSelection: false,
                    scrollBeyondLastLine: false,
                    automaticLayout: true,
                    tabSize: 2,
                    wordWrap: 'on',
                    folding: true,
                    lineDecorationsWidth: 10,
                    lineNumbersMinChars: 3,
                    glyphMargin: false,
                    renderLineHighlight: 'all',
                    selectOnLineNumbers: true,
                    smoothScrolling: true,
                    cursorBlinking: 'smooth',
                    cursorSmoothCaretAnimation: 'on',
                    contextmenu: true,
                    mouseWheelZoom: true,
                  }}
                />
              </div>
            </CardContent>
          </Card>
        </motion.div>

        {/* Sidebar */}
        <motion.div
          className="space-y-4"
          initial={{ opacity: 0, x: 20 }}
          animate={{ opacity: 1, x: 0 }}
          transition={{ duration: 0.3, delay: 0.2 }}
        >
          {/* Validation Results */}
          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-sm flex items-center gap-2">
                <CheckCircle className="h-4 w-4" />
                Validation
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-3">
              {validationResults ? (
                <div className="space-y-2">
                  <div className={`flex items-center gap-2 text-sm ${
                    validationResults.isValid ? 'text-success' : 'text-destructive'
                  }`}>
                    {validationResults.isValid ? (
                      <CheckCircle className="h-4 w-4" />
                    ) : (
                      <AlertCircle className="h-4 w-4" />
                    )}
                    {validationResults.isValid ? 'Valid DSL' : 'Invalid DSL'}
                  </div>
                  
                  {validationResults.errors.length > 0 && (
                    <div className="space-y-1">
                      <Separator />
                      <div className="text-xs font-medium text-muted-foreground">
                        Errors:
                      </div>
                      {validationResults.errors.map((error, index) => (
                        <div key={index} className="text-xs text-destructive bg-destructive/10 p-2 rounded">
                          {error}
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              ) : (
                <div className="text-sm text-muted-foreground">
                  Click &quot;Validate&quot; to check your DSL syntax
                </div>
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-sm flex items-center gap-2">
                <Link2 className="h-4 w-4" />
                Contract Sources
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-2">
              <select
                value={sourceType}
                onChange={(event) => setSourceType(event.target.value as 'loan' | 'consulting')}
                className="border-input placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-ring/50 dark:bg-input/30 flex h-8 w-full rounded-md border bg-transparent px-3 text-sm shadow-xs transition-[color,box-shadow] outline-none focus-visible:ring-[3px] disabled:cursor-not-allowed disabled:opacity-50"
              >
                <option value="loan">Loan Agreements</option>
                <option value="consulting">Consulting Agreements</option>
              </select>
              <Button
                variant="outline"
                size="sm"
                className="w-full justify-start gap-2"
                onClick={loadSources}
                disabled={isLoadingSources}
              >
                <Sparkles className="h-4 w-4" />
                {isLoadingSources ? 'Loading Sources...' : 'Load Sources'}
              </Button>
              {sourceUrls.length === 0 ? (
                <div className="text-xs text-muted-foreground">
                  {isLoadingSources ? 'Loading URLs...' : 'No sources loaded yet.'}
                </div>
              ) : (
                <div className="max-h-40 overflow-y-auto space-y-2">
                  {sourceUrls.map((url) => (
                    <Button
                      key={url}
                      variant="outline"
                      size="sm"
                      className="w-full justify-start text-left text-xs"
                      onClick={() => {
                        handleGenerateContractFromUrl(undefined, url)
                      }}
                    >
                      {url}
                    </Button>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>

          {/* Quick Actions */}
          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-sm flex items-center gap-2">
                <Zap className="h-4 w-4" />
                Quick Actions
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-2">
              <input
                id={uploadInputId}
                type="file"
                accept=".dsl,text/plain"
                className="hidden"
                onChange={(e) => handleUploadFile(e.target.files?.[0] ?? null)}
              />

              <Button
                variant="outline"
                size="sm"
                className="w-full justify-start gap-2"
                onClick={() => document.getElementById(uploadInputId)?.click()}
              >
                <FileText className="h-4 w-4" />
                Upload DSL
              </Button>

              <div className="space-y-2">
                <input
                  ref={remoteUrlInputRef}
                  value={remoteUrl}
                  onChange={(e) => setRemoteUrl(e.target.value)}
                  placeholder="https://..."
                  className="border-input placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-ring/50 dark:bg-input/30 flex h-8 w-full rounded-md border bg-transparent px-3 text-sm shadow-xs transition-[color,box-shadow] outline-none focus-visible:ring-[3px] disabled:cursor-not-allowed disabled:opacity-50"
                />
                <input
                  value={remoteUserAgent}
                  onChange={(e) => setRemoteUserAgent(e.target.value)}
                  placeholder="User-Agent (optional; needed for sec.gov)"
                  className="border-input placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-ring/50 dark:bg-input/30 flex h-8 w-full rounded-md border bg-transparent px-3 text-sm shadow-xs transition-[color,box-shadow] outline-none focus-visible:ring-[3px] disabled:cursor-not-allowed disabled:opacity-50"
                />
                <Button
                  size="sm"
                  className="w-full justify-start gap-2"
                  onClick={() => handleGenerateContractFromUrl()}
                  disabled={isGeneratingFromUrl || !remoteUrl.trim()}
                >
                  <Play className="h-4 w-4" />
                  {isGeneratingFromUrl ? 'Generating...' : 'Generate Smart Contract'}
                </Button>
              </div>

              <Dialog>
                <DialogTrigger asChild>
                  <Button
                    variant="outline"
                    size="sm"
                    className="w-full justify-start gap-2"
                    onClick={() => loadSampleList()}
                  >
                    <Sparkles className="h-4 w-4" />
                    Load Sample
                  </Button>
                </DialogTrigger>
                <DialogContent className="max-w-2xl">
                  <DialogHeader>
                    <DialogTitle>Sample Contracts</DialogTitle>
                  </DialogHeader>
                  {isLoadingSamples ? (
                    <div className="text-sm text-muted-foreground">Loading samples...</div>
                  ) : sampleNames.length === 0 ? (
                    <div className="text-sm text-muted-foreground">No samples found.</div>
                  ) : (
                    <div className="grid gap-2">
                      {sampleNames.map((name) => (
                        <Button
                          key={name}
                          variant="outline"
                          size="sm"
                          className="justify-start"
                          onClick={() => handleLoadSample(name)}
                        >
                          {name}
                        </Button>
                      ))}
                    </div>
                  )}
                </DialogContent>
              </Dialog>
              
              <Button
                variant="outline"
                size="sm"
                className="w-full justify-start gap-2"
                onClick={() => setCurrentDSL('')}
              >
                <FileText className="h-4 w-4" />
                New Contract
              </Button>
            </CardContent>
          </Card>

          <Dialog open={isMissingDialogOpen} onOpenChange={setIsMissingDialogOpen}>
            <DialogContent className="max-w-xl">
              <DialogHeader>
                <DialogTitle>Missing Contract Details</DialogTitle>
              </DialogHeader>
              <div className="space-y-3">
                {missingFields.map((field) => (
                  <div key={field} className="space-y-1">
                    <div className="text-xs font-medium text-muted-foreground">
                      {formatFieldLabel(field)}
                    </div>
                    <input
                      value={missingValues[field] ?? ''}
                      onChange={(event) =>
                        setMissingValues((prev) => ({ ...prev, [field]: event.target.value }))
                      }
                      placeholder={requiredFields.includes(field) ? 'Required' : 'Optional'}
                      className="border-input placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-ring/50 dark:bg-input/30 flex h-8 w-full rounded-md border bg-transparent px-3 text-sm shadow-xs transition-[color,box-shadow] outline-none focus-visible:ring-[3px] disabled:cursor-not-allowed disabled:opacity-50"
                    />
                    {sampleAddresses[field] && missingValues[field]?.trim() && !addressPattern.test(missingValues[field]) && (
                      <div className="text-xs text-destructive">Enter a valid 0x address</div>
                    )}
                  </div>
                ))}
                <div className="flex gap-2">
                  <Button
                    className="flex-1"
                    onClick={handleMissingInfoSubmit}
                    disabled={missingIncomplete || isGeneratingFromUrl}
                  >
                    {isGeneratingFromUrl ? 'Generating...' : 'Generate Smart Contract'}
                  </Button>
                  <Button
                    variant="outline"
                    className="flex-1"
                    onClick={() => setIsMissingDialogOpen(false)}
                  >
                    Cancel
                  </Button>
                </div>
                {Object.keys(extractedTerms).length > 0 && (
                  <div className="text-xs text-muted-foreground">
                    Extracted fields are pre-filled. Update them if needed.
                  </div>
                )}
              </div>
            </DialogContent>
          </Dialog>

          <Dialog open={isAddressDialogOpen} onOpenChange={setIsAddressDialogOpen}>
            <DialogContent className="max-w-xl">
              <DialogHeader>
                <DialogTitle>Replace Placeholder Addresses</DialogTitle>
              </DialogHeader>
              <div className="space-y-3">
                {addressRoles.map((role) => (
                  <div key={role} className="space-y-1">
                    <div className="text-xs font-medium text-muted-foreground">
                      {formatFieldLabel(role)} Address
                    </div>
                    {extractedTerms[`${role}_name`] && (
                      <div className="text-xs text-muted-foreground">
                        {extractedTerms[`${role}_name`]}
                      </div>
                    )}
                    <input
                      value={addressValues[role] ?? ''}
                      onChange={(event) =>
                        setAddressValues((prev) => ({ ...prev, [role]: event.target.value }))
                      }
                      placeholder={sampleAddresses[role] || '0x...'}
                      className="border-input placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-ring/50 dark:bg-input/30 flex h-8 w-full rounded-md border bg-transparent px-3 text-sm shadow-xs transition-[color,box-shadow] outline-none focus-visible:ring-[3px] disabled:cursor-not-allowed disabled:opacity-50"
                    />
                    {addressValues[role]?.trim() && !addressPattern.test(addressValues[role]) && (
                      <div className="text-xs text-destructive">Enter a valid 0x address</div>
                    )}
                  </div>
                ))}
                <div className="flex gap-2">
                  <Button
                    className="flex-1"
                    onClick={handleAddressSubmit}
                    disabled={addressIncomplete || isGeneratingFromUrl}
                  >
                    {isGeneratingFromUrl ? 'Generating...' : 'Update Addresses & Regenerate'}
                  </Button>
                  <Button
                    variant="outline"
                    className="flex-1"
                    onClick={() => setIsAddressDialogOpen(false)}
                  >
                    Skip
                  </Button>
                </div>
                <div className="text-xs text-muted-foreground">
                  Sample addresses are pre-filled for convenience. Replace them before deployment.
                </div>
              </div>
            </DialogContent>
          </Dialog>

          {/* Syntax Help */}
          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-sm">DSL Syntax Guide</CardTitle>
            </CardHeader>
            <CardContent className="space-y-2 text-xs">
              <div className="space-y-1">
                <div className="font-medium text-primary">Basic Structure:</div>
                <div className="font-mono bg-muted p-2 rounded text-xs">
                  contract Name {'{'}
                  <br />
                  &nbsp;&nbsp;parties {'{ ... }'}
                  <br />
                  &nbsp;&nbsp;terms {'{ ... }'}
                  <br />
                  {'}'}
                </div>
              </div>
              
              <Separator />
              
              <div className="space-y-1">
                <div className="font-medium text-primary">Keywords:</div>
                <div className="grid grid-cols-2 gap-1 text-xs">
                  <Badge variant="outline" className="text-xs">contract</Badge>
                  <Badge variant="outline" className="text-xs">parties</Badge>
                  <Badge variant="outline" className="text-xs">terms</Badge>
                  <Badge variant="outline" className="text-xs">conditions</Badge>
                </div>
              </div>
            </CardContent>
          </Card>
        </motion.div>
      </div>
    </div>
  )
}
