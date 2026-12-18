import React from 'react';
import { InvoiceStatus } from '../types';

const STATUS_STYLES: Partial<Record<InvoiceStatus, { label: string; classes: string }>> = {
  NEEDS_REVIEW: {
    label: 'Needs Review',
    classes: 'bg-amber-100 text-amber-900 border-amber-300',
  },
  VERIFIED: {
    label: 'Verified (Eligible)',
    classes: 'bg-emerald-100 text-emerald-900 border-emerald-300',
  },
  POSSIBLE_DUPLICATE: {
    label: 'Possible Duplicate',
    classes: 'bg-red-100 text-red-900 border-red-300',
  },
};

export const StatusBadge: React.FC<{ status: InvoiceStatus }> = ({ status }) => {
  const cfg = STATUS_STYLES[status] ?? STATUS_STYLES.NEEDS_REVIEW!;
  return (
    <span
      className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium border ${cfg.classes}`}
    >
      {cfg.label}
    </span>
  );
};
