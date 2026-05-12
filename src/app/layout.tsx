import type { Metadata } from 'next'
import './globals.css'
import { Toaster } from '@/components/ui/sonner'

export const metadata: Metadata = {
  title: 'Smart Contract Automation | DSL to Solidity Compiler',
  description: 'Deterministic DSL-to-Solidity translation with a tree-based Java generator.',
  keywords: ['smart contracts', 'blockchain', 'solidity', 'DSL', 'automation'],
}

export const viewport = {
  width: 'device-width',
  initialScale: 1,
}

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className="dark">
      <body
        className="antialiased min-h-screen bg-background text-foreground"
      >
        {children}
        <Toaster 
          position="bottom-right"
          toastOptions={{
            style: {
              background: 'oklch(0.08 0 0)',
              border: '1px solid oklch(0.2 0 0)',
              color: 'oklch(0.98 0 0)',
            },
          }}
        />
      </body>
    </html>
  )
}
