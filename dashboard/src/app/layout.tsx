import type { Metadata } from 'next';
import './globals.css';

export const metadata: Metadata = {
  title: 'Post-Quantum Update Protocol Dashboard',
  description: 'IoT Device Management - Secure Update & Rollback Protection',
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en">
      <body className="antialiased">{children}</body>
    </html>
  );
}
