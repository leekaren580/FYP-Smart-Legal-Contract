'use client'

import { motion } from 'framer-motion'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Separator } from '@/components/ui/separator'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Progress } from '@/components/ui/progress'
import {
  Shield,
  CheckCircle,
  AlertTriangle,
  Clock,
  Bug,
  FileText,
  Code,
  Activity,
} from 'lucide-react'
import { useAppStore } from '@/lib/store'
import { toast } from 'sonner'

function getSeverityBadgeVariant(severity: string) {
  switch (severity) {
    case 'critical':
    case 'high':
      return 'destructive'
    case 'medium':
      return 'secondary'
    default:
      return 'outline'
  }
}

export function VerificationDashboard() {
  const {
    solidityContracts,
    activeSolidityContract,
    verifyContract,
    verificationResults,
    isVerifying,
    verificationTime,
  } = useAppStore()

  const activeContract = solidityContracts.find((c) => c.id === activeSolidityContract)

  const handleAnalyze = async () => {
    if (!activeContract) {
      toast.error('No contract selected', { description: 'Generate Solidity first.' })
      return
    }
    try {
      await verifyContract(activeContract.id)
    } catch {
      toast.error('Analysis failed', { description: 'An error occurred during analysis.' })
    }
  }

  if (!activeContract) {
    return (
      <motion.div
        className="flex flex-col items-center justify-center h-full text-center space-y-6"
        initial={{ opacity: 0, scale: 0.95 }}
        animate={{ opacity: 1, scale: 1 }}
        transition={{ duration: 0.3 }}
      >
        <div className="h-24 w-24 rounded-full bg-gradient-to-br from-primary to-success flex items-center justify-center">
          <Shield className="h-12 w-12 text-primary-foreground" />
        </div>
        <div className="space-y-2">
          <h3 className="text-xl font-semibold">No Contract Selected</h3>
          <p className="text-muted-foreground max-w-md">Generate Solidity and compile it to see real results here.</p>
        </div>
        <Button onClick={() => useAppStore.getState().setActiveTab('generator')} className="gap-2">
          <Code className="h-4 w-4" />
          Go to Generator
        </Button>
      </motion.div>
    )
  }

  const score = activeContract.securityScore ?? 0
  const status = activeContract.verificationStatus

  return (
    <div className="flex flex-col h-full gap-6">
      <motion.div initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.3 }}>
        <Card className="glass">
          <CardHeader className="pb-3">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="h-10 w-10 rounded-lg bg-gradient-to-br from-success to-primary flex items-center justify-center">
                  <Shield className="h-5 w-5 text-primary-foreground" />
                </div>
                <div>
                  <CardTitle className="text-xl">Analysis & AST Viewer</CardTitle>
                  <p className="text-sm text-muted-foreground">Real compilation output + Solidity AST from `solc`</p>
                </div>
              </div>

              <div className="flex items-center gap-2">
                <Badge variant="outline" className="gap-1">
                  <Activity className="h-3 w-3" />
                  `solc`
                </Badge>
                <Badge
                  variant={status === 'verified' ? 'default' : status === 'failed' ? 'destructive' : 'secondary'}
                  className="gap-1"
                >
                  {status === 'verified' ? <CheckCircle className="h-3 w-3" /> : <AlertTriangle className="h-3 w-3" />}
                  {status === 'verified' ? 'Verified' : status === 'failed' ? 'Issues' : 'Pending'}
                </Badge>
              </div>
            </div>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
              <Card>
                <CardHeader className="pb-3">
                  <CardTitle className="text-sm">Security Score</CardTitle>
                </CardHeader>
                <CardContent className="space-y-2">
                  <div className="text-3xl font-bold">{score}%</div>
                  <Progress value={score} className="h-2" />
                  <div className="text-xs text-muted-foreground">
                    {verificationTime > 0 ? `Last run: ${(verificationTime / 1000).toFixed(1)}s` : 'Run analysis to compute'}
                  </div>
                </CardContent>
              </Card>

              <Card>
                <CardHeader className="pb-3">
                  <CardTitle className="text-sm">Compilation</CardTitle>
                </CardHeader>
                <CardContent className="space-y-2">
                  <div className="flex items-center gap-2 text-sm">
                    {activeContract.compilationStatus === 'success' ? (
                      <CheckCircle className="h-4 w-4 text-success" />
                    ) : activeContract.compilationStatus === 'error' ? (
                      <AlertTriangle className="h-4 w-4 text-destructive" />
                    ) : (
                      <Clock className="h-4 w-4 text-muted-foreground" />
                    )}
                    <span>
                      {activeContract.compilationStatus === 'success'
                        ? 'Compiled'
                        : activeContract.compilationStatus === 'error'
                          ? 'Errors'
                          : 'Not compiled'}
                    </span>
                  </div>
                  <div className="text-xs text-muted-foreground">
                    Bytecode: {activeContract.bytecodeSize !== undefined ? `${activeContract.bytecodeSize} bytes` : '—'}
                  </div>
                </CardContent>
              </Card>

              <Card>
                <CardHeader className="pb-3">
                  <CardTitle className="text-sm">Actions</CardTitle>
                </CardHeader>
                <CardContent className="space-y-2">
                  <Button className="w-full gap-2" onClick={handleAnalyze} disabled={isVerifying}>
                    {isVerifying ? <Clock className="h-4 w-4 animate-spin" /> : <Bug className="h-4 w-4" />}
                    {isVerifying ? 'Analyzing…' : 'Run Analysis'}
                  </Button>
                  <div className="text-xs text-muted-foreground">
                    Uses real compiler output and computed checks.
                  </div>
                </CardContent>
              </Card>
            </div>

            <Separator />

            <Tabs defaultValue="results">
              <TabsList className="grid w-full grid-cols-4">
                <TabsTrigger value="results" className="gap-2">
                  <Bug className="h-4 w-4" />
                  Results
                </TabsTrigger>
                <TabsTrigger value="dslAst" className="gap-2">
                  <FileText className="h-4 w-4" />
                  DSL AST
                </TabsTrigger>
                <TabsTrigger value="javaSolidityAst" className="gap-2">
                  <Code className="h-4 w-4" />
                  Solidity AST
                </TabsTrigger>
                <TabsTrigger value="solcAst" className="gap-2">
                  <Activity className="h-4 w-4" />
                  `solc` AST
                </TabsTrigger>
              </TabsList>

              <TabsContent value="results" className="mt-4 space-y-3">
                {verificationResults.length === 0 ? (
                  <div className="text-sm text-muted-foreground">
                    {verificationTime > 0 ? 'No issues detected.' : 'Run analysis to generate results.'}
                  </div>
                ) : (
                  <div className="space-y-3">
                    {verificationResults.map((result, index) => (
                      <div key={index} className="border border-border rounded-lg p-4 space-y-2">
                        <div className="flex items-center gap-2">
                          <Badge variant={getSeverityBadgeVariant(result.severity)}>{result.severity.toUpperCase()}</Badge>
                          <Badge variant="outline">{result.type}</Badge>
                        </div>
                        <div className="text-sm font-medium">{result.message}</div>
                        {result.suggestion && (
                          <div className="text-xs text-muted-foreground bg-muted/50 p-2 rounded">{result.suggestion}</div>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </TabsContent>

              <TabsContent value="dslAst" className="mt-4">
                <pre className="text-xs bg-muted/50 p-4 rounded overflow-auto max-h-[60vh]">
                  {JSON.stringify(activeContract.dslAst ?? null, null, 2)}
                </pre>
              </TabsContent>

              <TabsContent value="javaSolidityAst" className="mt-4">
                <pre className="text-xs bg-muted/50 p-4 rounded overflow-auto max-h-[60vh]">
                  {JSON.stringify(activeContract.solidityAst ?? null, null, 2)}
                </pre>
              </TabsContent>

              <TabsContent value="solcAst" className="mt-4">
                <pre className="text-xs bg-muted/50 p-4 rounded overflow-auto max-h-[60vh]">
                  {JSON.stringify(activeContract.compilerAst ?? null, null, 2)}
                </pre>
              </TabsContent>
            </Tabs>
          </CardContent>
        </Card>
      </motion.div>
    </div>
  )
}
