import React from 'react';

interface FooterProps {}

export const Footer: React.FC<FooterProps> = () => {
  return (
    <footer className="border-t border-[#1a1a1a] mt-auto">
      <div className="max-w-5xl mx-auto px-5 py-6 flex flex-wrap items-center justify-between gap-4 text-[11px] text-neutral-600">
        <span>© {new Date().getFullYear()} SCVBT</span>
      </div>
    </footer>
  );
};
