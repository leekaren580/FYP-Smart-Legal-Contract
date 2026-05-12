'use client'

import { useRef, useState } from 'react'
import { motion } from 'framer-motion'
import Editor, { type OnMount } from '@monaco-editor/react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Separator } from '@/components/ui/separator'
import { Progress } from '@/components/ui/progress'
import { 
  Code, 
  Download, 
  Copy, 
  Play, 
  CheckCircle, 
  AlertTriangle,
  Zap,
  Clock,
  FileCode,
  Gauge,
  Shield,
  ExternalLink,
  Sparkles
} from 'lucide-react'
import { useAppStore } from '@/lib/store'
import { toast } from 'sonner'

export function SolidityGenerator() {
  const {
    currentSolidity,
    solidityContracts,
    activeSolidityContract,
    compileSolidity,
    verifyContract,
    setActiveTab
  } = useAppStore()

  const [isCompiling, setIsCompiling] = useState(false)
  type MonacoEditor = Parameters<OnMount>[0]
  const editorRef = useRef<MonacoEditor | null>(null)

  const activeContract = solidityContracts.find(c => c.id === activeSolidityContract)

  const analysis = activeContract?.analysis

  const handleEditorDidMount: OnMount = (editor, monaco) => {
    editorRef.current = editor

    // Define Solidity theme
    monaco.editor.defineTheme('solidity-dark', {
      base: 'vs-dark',
      inherit: true,
      rules: [
        { token: 'keyword', foreground: '569cd6', fontStyle: 'bold' },
        { token: 'keyword.pragma', foreground: 'c586c0' },
        { token: 'keyword.contract', foreground: '4ec9b0', fontStyle: 'bold' },
        { token: 'keyword.function', foreground: 'dcdcaa', fontStyle: 'bold' },
        { token: 'keyword.modifier', foreground: '9cdcfe' },
        { token: 'type', foreground: '4ec9b0' },
        { token: 'number', foreground: 'b5cea8' },
        { token: 'string', foreground: 'ce9178' },
        { token: 'comment', foreground: '6a9955', fontStyle: 'italic' },
        { token: 'address', foreground: 'd7ba7d' },
      ],
      colors: {
        'editor.background': '#0c0c0c',
        'editor.foreground': '#f8f8f2',
        'editorLineNumber.foreground': '#6e7681',
        'editor.selectionBackground': '#264f78',
        'editor.lineHighlightBackground': '#1a1a1a',
      },
    })

    monaco.editor.setTheme('solidity-dark')
  }

  const handleCompile = async () => {
    if (!activeContract) return

    setIsCompiling(true)

    try {
      await compileSolidity(activeContract.id)

      const updated = useAppStore
        .getState()
        .solidityContracts.find((c) => c.id === activeContract.id)

      if (updated?.compilationStatus === 'success') {
        toast.success('Compilation successful!', {
          description: `Bytecode size: ${(updated.bytecodeSize ?? 0).toLocaleString()} bytes`,
        })
      } else {
        toast.error('Compilation failed', {
          description: updated?.compilationErrors?.[0] || 'Please check your Solidity code for errors.',
        })
      }
    } catch {
      toast.error('Compilation failed', {
        description: 'Compilation service error.',
      })
    } finally {
      setIsCompiling(false)
    }
  }

  const handleVerify = async () => {
    if (!activeContract) return

    try {
      await verifyContract(activeContract.id)

      const updated = useAppStore
        .getState()
        .solidityContracts.find((c) => c.id === activeContract.id)

      toast.success('Analysis completed!', {
        description: updated?.verificationStatus === 'verified' ? 'No critical issues detected.' : 'Issues detected.',
        action: {
          label: 'View Results',
          onClick: () => setActiveTab('verification'),
        },
      })
    } catch {
      toast.error('Analysis failed', {
        description: 'An error occurred during analysis.',
      })
    }
  }

  const handleCopyCode = () => {
    if (currentSolidity) {
      navigator.clipboard.writeText(currentSolidity)
      toast.success('Code copied!', {
        description: 'Solidity code has been copied to clipboard.',
      })
    }
  }

  const handleDownload = () => {
    if (currentSolidity) {
      const blob = new Blob([currentSolidity], { type: 'text/plain' })
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `${activeContract?.id || 'contract'}.sol`
      document.body.appendChild(a)
      a.click()
      document.body.removeChild(a)
      URL.revokeObjectURL(url)
      
      toast.success('Download started!', {
        description: 'Solidity file is being downloaded.',
      })
    }
  }

  if (!currentSolidity) {
    return (
      <motion.div
        className="flex flex-col items-center justify-center h-full text-center space-y-6"
        initial={{ opacity: 0, scale: 0.9 }}
        animate={{ opacity: 1, scale: 1 }}
        transition={{ duration: 0.3 }}
      >
        <div className="h-24 w-24 rounded-full bg-gradient-to-br from-primary to-blockchain flex items-center justify-center">
          <Code className="h-12 w-12 text-primary-foreground" />
        </div>
        <div className="space-y-2">
          <h3 className="text-xl font-semibold">No Solidity Code Generated</h3>
          <p className="text-muted-foreground max-w-md">
            Generate Solidity code from your DSL contract to view it here. 
            Start by creating a contract in the DSL Editor.
          </p>
        </div>
        <Button 
          onClick={() => setActiveTab('editor')} 
          className="gap-2 animate-pulse-glow"
        >
          <FileCode className="h-4 w-4" />
          Go to DSL Editor
        </Button>
      </motion.div>
    )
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
                <div className="h-10 w-10 rounded-lg bg-gradient-to-br from-blockchain to-primary flex items-center justify-center">
                  <Code className="h-5 w-5 text-primary-foreground" />
                </div>
                <div>
                  <CardTitle className="text-xl">Solidity Generator</CardTitle>
                  <p className="text-sm text-muted-foreground">
                    Generated smart contract code ready for deployment
                  </p>
                </div>
              </div>
              
              <div className="flex items-center gap-2">
                <Badge variant="outline" className="gap-1">
                  <FileCode className="h-3 w-3" />
                  Solidity ^0.8.19
                </Badge>
                {activeContract && (
                  <Badge 
                    variant={activeContract.compilationStatus === 'success' ? "default" : 
                            activeContract.compilationStatus === 'error' ? "destructive" : "secondary"}
                    className="gap-1"
                  >
                    {activeContract.compilationStatus === 'success' ? (
                      <CheckCircle className="h-3 w-3" />
                    ) : activeContract.compilationStatus === 'error' ? (
                      <AlertTriangle className="h-3 w-3" />
                    ) : (
                      <Clock className="h-3 w-3" />
                    )}
                    {activeContract.compilationStatus === 'success' ? 'Compiled' : 
                     activeContract.compilationStatus === 'error' ? 'Error' : 'Pending'}
                  </Badge>
                )}
              </div>
            </div>
          </CardHeader>
        </Card>
      </motion.div>

      {/* Main Content */}
      <div className="flex-1 grid grid-cols-1 xl:grid-cols-4 gap-6">
        {/* Code Editor */}
        <motion.div
          className="xl:col-span-3"
          initial={{ opacity: 0, x: -20 }}
          animate={{ opacity: 1, x: 0 }}
          transition={{ duration: 0.3, delay: 0.1 }}
        >
          <Card className="h-full">
            <CardHeader className="pb-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Sparkles className="h-4 w-4 text-blockchain" />
                  <span className="font-medium">Generated Contract</span>
                </div>
                
                <div className="flex items-center gap-2">
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={handleCopyCode}
                    className="gap-2"
                  >
                    <Copy className="h-4 w-4" />
                    Copy
                  </Button>
                  
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={handleDownload}
                    className="gap-2"
                  >
                    <Download className="h-4 w-4" />
                    Download
                  </Button>
                  
                  <Button
                    onClick={handleCompile}
                    disabled={isCompiling}
                    className="gap-2"
                    size="sm"
                  >
                    {isCompiling ? (
                      <Clock className="h-4 w-4 animate-spin" />
                    ) : (
                      <Play className="h-4 w-4" />
                    )}
                    Compile
                  </Button>
                  
                  <Button
                    onClick={handleVerify}
                    disabled={!activeContract || activeContract.compilationStatus !== 'success'}
                    className="gap-2 animate-pulse-glow"
                    size="sm"
                  >
                    <Shield className="h-4 w-4" />
                    Analyze
                  </Button>
                </div>
              </div>
              
              {isCompiling && (
                <div className="space-y-2">
                  <div className="flex items-center justify-between text-sm">
                    <span className="text-muted-foreground">Compiling contract...</span>
                  </div>
                  <Progress value={65} className="h-1" />
                </div>
              )}
            </CardHeader>
            
            <CardContent className="p-0">
              <div className="h-[600px] rounded-b-lg overflow-hidden">
                <Editor
                  height="100%"
                  language="sol"
                  value={currentSolidity}
                  onMount={handleEditorDidMount}
                  options={{
                    readOnly: true,
                    minimap: { enabled: true },
                    fontSize: 14,
                    lineNumbers: 'on',
                    roundedSelection: false,
                    scrollBeyondLastLine: false,
                    automaticLayout: true,
                    tabSize: 4,
                    wordWrap: 'on',
                    folding: true,
                    lineDecorationsWidth: 10,
                    lineNumbersMinChars: 3,
                    glyphMargin: false,
                    renderLineHighlight: 'all',
                    selectOnLineNumbers: true,
                    smoothScrolling: true,
                    cursorBlinking: 'smooth',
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
          {/* Contract Analysis */}
          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-sm flex items-center gap-2">
                <Gauge className="h-4 w-4" />
                Code Analysis
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="space-y-3">
                <div className="space-y-2">
                  <div className="flex items-center justify-between text-sm">
                    <span className="text-muted-foreground">Complexity</span>
                    <span className="font-medium">{analysis?.complexityScore ?? 0}%</span>
                  </div>
                  <Progress value={analysis?.complexityScore ?? 0} className="h-2" />
                </div>

                <div className="space-y-2">
                  <div className="flex items-center justify-between text-sm">
                    <span className="text-muted-foreground">Security Score</span>
                    <span className="font-medium text-success">{analysis?.securityScore ?? activeContract?.securityScore ?? 0}%</span>
                  </div>
                  <Progress value={analysis?.securityScore ?? activeContract?.securityScore ?? 0} className="h-2" />
                </div>

                <Separator />

                <div className="space-y-1">
                  <div className="text-sm font-medium">Gas Estimate</div>
                  <div className="text-lg font-bold text-blockchain">
                    {(analysis?.gasEstimate ?? activeContract?.gasEstimate ?? 0).toLocaleString()}
                  </div>
                  <div className="text-xs text-muted-foreground">Bytecode-based estimate</div>
                </div>

                {activeContract?.bytecodeSize !== undefined && (
                  <div className="space-y-1">
                    <div className="text-sm font-medium">Bytecode Size</div>
                    <div className="text-lg font-bold">{activeContract.bytecodeSize.toLocaleString()} bytes</div>
                    <div className="text-xs text-muted-foreground">From `solc` compilation</div>
                  </div>
                )}
              </div>
            </CardContent>
          </Card>

          {/* Compilation Status */}
          {activeContract && (
            <Card>
              <CardHeader className="pb-3">
                <CardTitle className="text-sm flex items-center gap-2">
                  <CheckCircle className="h-4 w-4" />
                  Compilation
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-3">
                <div className={`flex items-center gap-2 text-sm ${
                  activeContract.compilationStatus === 'success' ? 'text-success' : 
                  activeContract.compilationStatus === 'error' ? 'text-destructive' : 
                  'text-muted-foreground'
                }`}>
                  {activeContract.compilationStatus === 'success' ? (
                    <CheckCircle className="h-4 w-4" />
                  ) : activeContract.compilationStatus === 'error' ? (
                    <AlertTriangle className="h-4 w-4" />
                  ) : (
                    <Clock className="h-4 w-4" />
                  )}
                  {activeContract.compilationStatus === 'success' ? 'Compilation Successful' : 
                   activeContract.compilationStatus === 'error' ? 'Compilation Failed' : 
                   'Compilation Pending'}
                </div>
                
                {activeContract.gasEstimate && (
                  <div className="space-y-1">
                    <Separator />
                    <div className="text-xs font-medium text-muted-foreground">
                      Gas Estimate:
                    </div>
                    <div className="text-sm font-mono">
                      {activeContract.gasEstimate.toLocaleString()} gas
                    </div>
                  </div>
                )}
              </CardContent>
            </Card>
          )}

          {/* Optimization Suggestions */}
          {currentSolidity && (
            <Card>
              <CardHeader className="pb-3">
                <CardTitle className="text-sm flex items-center gap-2">
                  <Zap className="h-4 w-4" />
                  Optimizations
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-2">
                {!currentSolidity.includes('nonReentrant') && (
                  <div className="text-xs bg-muted/50 p-2 rounded">Add `nonReentrant` to payable/external value transfers</div>
                )}
                {!currentSolidity.includes('emit ') && (
                  <div className="text-xs bg-muted/50 p-2 rounded">Add events for state changes and critical actions</div>
                )}
                {(analysis?.complexity.functions ?? 0) > 10 && (
                  <div className="text-xs bg-muted/50 p-2 rounded">Consider splitting into smaller modules to reduce complexity</div>
                )}
                {(analysis?.complexity.branches ?? 0) === 0 && (
                  <div className="text-xs bg-muted/50 p-2 rounded">Consider adding explicit guard checks for critical paths</div>
                )}
              </CardContent>
            </Card>
          )}

          {/* Quick Actions */}
          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-sm flex items-center gap-2">
                <ExternalLink className="h-4 w-4" />
                Deploy
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-2">
              <Button
                variant="outline"
                size="sm"
                className="w-full justify-start gap-2"
                disabled={!activeContract || activeContract.compilationStatus !== 'success'}
              >
                <ExternalLink className="h-4 w-4" />
                Deploy to Testnet
              </Button>
              
              <Button
                variant="outline"
                size="sm"
                className="w-full justify-start gap-2"
                disabled={!activeContract || activeContract.compilationStatus !== 'success'}
              >
                <FileCode className="h-4 w-4" />
                Open in Remix
              </Button>
            </CardContent>
          </Card>
        </motion.div>
      </div>
    </div>
  )
}
