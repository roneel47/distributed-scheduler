import React from 'react';

const STATUS_STYLES = {
  // Job statuses
  ACTIVE:   'bg-emerald-900/40 text-emerald-300 border border-emerald-700/50',
  INACTIVE: 'bg-slate-800/60 text-slate-400 border border-slate-600/50',
  // Execution statuses
  SUCCESS:  'bg-emerald-900/40 text-emerald-300 border border-emerald-700/50',
  FAILED:   'bg-red-900/40 text-red-300 border border-red-700/50',
  RUNNING:  'bg-blue-900/40 text-blue-300 border border-blue-600/50',
  QUEUED:   'bg-amber-900/40 text-amber-300 border border-amber-700/50',
  RETRYING: 'bg-purple-900/40 text-purple-300 border border-purple-700/50',
  // Worker statuses
  ONLINE:   'bg-emerald-900/40 text-emerald-300 border border-emerald-700/50',
  OFFLINE:  'bg-red-900/40 text-red-300 border border-red-700/50',
  BUSY:     'bg-blue-900/40 text-blue-300 border border-blue-600/50',
};

const STATUS_DOT = {
  ACTIVE: 'bg-emerald-400', ONLINE: 'bg-emerald-400',
  RUNNING: 'bg-blue-400 animate-pulse', BUSY: 'bg-blue-400 animate-pulse',
  QUEUED: 'bg-amber-400', RETRYING: 'bg-purple-400 animate-pulse',
  FAILED: 'bg-red-400', INACTIVE: 'bg-slate-500', OFFLINE: 'bg-red-400',
  SUCCESS: 'bg-emerald-400',
};

export default function StatusBadge({ status }) {
  if (!status) return null;
  const upper = status.toUpperCase();
  return (
    <span className={`inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-mono font-medium ${STATUS_STYLES[upper] || 'bg-slate-700 text-slate-300'}`}>
      <span className={`w-1.5 h-1.5 rounded-full ${STATUS_DOT[upper] || 'bg-slate-400'}`} />
      {upper}
    </span>
  );
}
