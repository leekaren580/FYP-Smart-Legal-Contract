'use client'

import { motion } from 'framer-motion'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { 
  Menu, 
  X, 
  Code, 
  Shield, 
  FileText,
} from 'lucide-react'
import { useAppStore } from '@/lib/store'

export function Header() {
  const { sidebarOpen, setSidebarOpen, activeTab, setActiveTab } = useAppStore()

  const navItems = [
    { id: 'editor', label: 'DSL Editor', icon: FileText },
    { id: 'generator', label: 'Solidity Generator', icon: Code },
    { id: 'verification', label: 'Verification', icon: Shield },
  ] as const

  return (
    <motion.header 
      className="sticky top-0 z-50 w-full border-b border-border/40 bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/60"
      initial={{ y: -100 }}
      animate={{ y: 0 }}
      transition={{ duration: 0.3 }}
    >
      <div className="container flex h-16 items-center justify-between px-4">
        {/* Left section - Logo and Navigation */}
        <div className="flex items-center gap-6">
          {/* Mobile menu toggle */}
          <Button
            variant="ghost"
            size="sm"
            className="md:hidden"
            onClick={() => setSidebarOpen(!sidebarOpen)}
          >
            {sidebarOpen ? <X className="h-4 w-4" /> : <Menu className="h-4 w-4" />}
          </Button>

          {/* Logo */}
          <motion.div 
            className="flex items-center gap-3"
            whileHover={{ scale: 1.02 }}
            transition={{ duration: 0.2 }}
          >
            <div className="relative">
              <div className="h-8 w-8 rounded-lg bg-gradient-to-br from-primary to-blockchain flex items-center justify-center">
                <Code className="h-4 w-4 text-primary-foreground" />
              </div>
              <div className="absolute -top-1 -right-1 h-3 w-3 rounded-full bg-success animate-pulse-glow" />
            </div>
            <div className="hidden sm:block">
              <h1 className="text-lg font-bold text-gradient">
                Smart Contract Automation
              </h1>
              <p className="text-xs text-muted-foreground">
                DSL to Solidity Compiler
              </p>
            </div>
          </motion.div>

          {/* Desktop Navigation */}
          <nav className="hidden md:flex items-center gap-1">
            {navItems.map((item) => {
              const Icon = item.icon
              const isActive = activeTab === item.id
              
              return (
                <motion.div key={item.id} whileHover={{ scale: 1.02 }} whileTap={{ scale: 0.98 }}>
                  <Button
                    variant={isActive ? "default" : "ghost"}
                    size="sm"
                    className={`gap-2 ${isActive ? 'animate-pulse-glow' : ''}`}
                    onClick={() => setActiveTab(item.id)}
                  >
                    <Icon className="h-4 w-4" />
                    {item.label}
                  </Button>
                </motion.div>
              )
            })}
          </nav>
        </div>

        {/* Right section - Status */}
        <div className="flex items-center gap-3">
          {/* Status indicators */}
          <div className="hidden lg:flex items-center gap-2">
            <Badge variant="outline" className="gap-1">
              <div className="h-2 w-2 rounded-full bg-success animate-pulse" />
              System Online
            </Badge>
            <Badge variant="secondary" className="gap-1">
              <Shield className="h-3 w-3" />
              Deterministic
            </Badge>
          </div>
        </div>
      </div>

      {/* Mobile Navigation */}
      {sidebarOpen && (
        <motion.div 
          className="md:hidden border-t border-border/40 bg-background/95 backdrop-blur"
          initial={{ opacity: 0, height: 0 }}
          animate={{ opacity: 1, height: 'auto' }}
          exit={{ opacity: 0, height: 0 }}
          transition={{ duration: 0.2 }}
        >
          <nav className="container px-4 py-3">
            <div className="grid grid-cols-2 gap-2">
              {navItems.map((item) => {
                const Icon = item.icon
                const isActive = activeTab === item.id
                
                return (
                  <motion.div key={item.id} whileTap={{ scale: 0.98 }}>
                    <Button
                      variant={isActive ? "default" : "ghost"}
                      size="sm"
                      className={`w-full gap-2 justify-start ${isActive ? 'animate-pulse-glow' : ''}`}
                      onClick={() => {
                        setActiveTab(item.id)
                        setSidebarOpen(false)
                      }}
                    >
                      <Icon className="h-4 w-4" />
                      {item.label}
                    </Button>
                  </motion.div>
                )
              })}
            </div>
          </nav>
        </motion.div>
      )}
    </motion.header>
  )
}
