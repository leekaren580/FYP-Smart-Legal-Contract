'use client'

import { motion, AnimatePresence } from 'framer-motion'
import { Header } from '@/components/header'
import { DSLEditor } from '@/components/dsl-editor'
import { SolidityGenerator } from '@/components/solidity-generator'
import { VerificationDashboard } from '@/components/verification-dashboard'
import { useAppStore } from '@/lib/store'

export default function Home() {
  const activeTab = useAppStore((state) => state.activeTab)

  const renderActiveComponent = () => {
    switch (activeTab) {
      case 'editor':
        return <DSLEditor />
      case 'generator':
        return <SolidityGenerator />
      case 'verification':
        return <VerificationDashboard />
      default:
        return <DSLEditor />
    }
  }

  return (
    <div className="min-h-screen bg-background">
      {/* Header */}
      <Header />
      
      {/* Main Content */}
      <main className="container mx-auto px-4 py-6">
        <AnimatePresence mode="wait">
          <motion.div
            key={activeTab}
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -20 }}
            transition={{ duration: 0.3 }}
            className="h-[calc(100vh-8rem)]"
          >
            {renderActiveComponent()}
          </motion.div>
        </AnimatePresence>
      </main>

      <div className="fixed inset-0 -z-10 overflow-hidden">
        <div className="absolute top-1/4 left-1/4 w-96 h-96 bg-primary/5 rounded-full blur-3xl" />
        <div className="absolute bottom-1/4 right-1/4 w-96 h-96 bg-blockchain/5 rounded-full blur-3xl" />
        <div
          className="absolute inset-0 opacity-[0.02]"
          style={{
            backgroundImage:
              'linear-gradient(rgba(255,255,255,0.1) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,0.1) 1px, transparent 1px)',
            backgroundSize: '50px 50px',
          }}
        />
      </div>
    </div>
  )
}
