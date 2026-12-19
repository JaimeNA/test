import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "PAW 2026 - Parla",
  description: "Aplicación web Parla",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="es">
      <body>{children}</body>
    </html>
  );
}