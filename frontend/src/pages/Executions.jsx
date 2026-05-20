import React, { useState, useCallback } from 'react';
import { Loader2, RefreshCw, ChevronDown, ChevronRight } from 'lucide-react';
import { executionsApi } from '../utils/api';
import { usePolling } from '../hooks/usePolling';
import { useWebSocket } from '../hooks/useWebSocket';
import StatusBadge from '../components/StatusBadge';

function fmtDt(ts) {
  if (!ts) return '—';
  const d = new Date(ts);
  return `${d.toLocaleDateString()} ${d.toLocaleTimeString()}`;
}

function fmtDuration(ms) {
  if (!ms && ms !== 0) return '—';
  if (ms < 1000) return `${ms}ms`;
  return `${(ms / 1000).toFixed(2)}s`;
}

function ExecutionRow({ exec }) {
  const [expanded, setExpanded] = useState(false);

  return (
    <>
      <tr
        onClick={() => setExpanded(e => !e)}
        className="hover:bg-slate-800/30 transition-colors cursor-pointer group"
      >
        <td className="px-5 py-3">
          <div className="flex items-center gap-1.5 text-slate-500">
            {expanded ? <ChevronDown size={13} /> : <ChevronRight size={13} />}
            <span className="text-slate-600 text-xs font-mono">#{exec.id}</span>
          </div>
        </td>
        <td className="px-5 py-3">
          <p className="text-white text-sm font-medium">{exec.jobName}</p>
          <p className="text-slate-600 text-xs">job id: {exec.jobId}</p>
        </td>
        <td className="px-5 py-3">
          <code className="text-slate-400 text-xs font-mono">{exec.workerId}</code>
        </td>
        <td className="px-5 py-3">
          <StatusBadge status={exec.status} />
        </td>
        <td className="px-5 py-3">
          <p className="text-slate-400 text-xs">{fmtDt(exec.startTime)}</p>
        </td>
        <td className="px-5 py-3">
          <span className="text-slate-400 text-xs font-mono">{fmtDuration(exec.durationMs)}</span>
        </td>
        <td className="px-5 py-3">
          {exec.retryCount > 0 && (
            <span className="text-amber-400 text-xs font-mono">×{exec.retryCount}</span>
          )}
        </td>
      </tr>
      {expanded && (
        <tr className="bg-slate-950/50">
          <td colSpan={7} className="px-5 pb-4 pt-2">
            <div className="space-y-2">
              {exec.result && (
                <div>
                  <p className="text-slate-500 text-xs mb-1 uppercase tracking-wide">Result</p>
                  <pre className="bg-slate-900 border border-slate-800 rounded-lg p-3 text-emerald-400 text-xs font-mono whitespace-pre-wrap break-all max-h-40 overflow-y-auto">
                    {exec.result}
                  </pre>
                </div>
              )}
              {exec.errorMessage && (
                <div>
                  <p className="text-slate-500 text-xs mb-1 uppercase tracking-wide">Error</p>
                  <pre className="bg-slate-900 border border-red-900/50 rounded-lg p-3 text-red-400 text-xs font-mono whitespace-pre-wrap break-all max-h-32 overflow-y-auto">
                    {exec.errorMessage}
                  </pre>
                </div>
              )}
            </div>
          </td>
        </tr>
      )}
    </>
  );
}

export default function Executions() {
  const [executions, setExecutions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);

  const fetchExecutions = useCallback(async () => {
    try {
      const res = await executionsApi.getAll(page, 50);
      setExecutions(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
    } catch (e) {
      console.error(e.message);
    } finally {
      setLoading(false);
    }
  }, [page]);

  usePolling(fetchExecutions, 4000);

  // Live updates - refetch when new execution arrives
  useWebSocket('/topic/execution_update', () => fetchExecutions());

  return (
    <div className="p-6 space-y-5">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-white text-2xl font-bold">Executions</h1>
          <p className="text-slate-500 text-sm mt-0.5">Click a row to view logs</p>
        </div>
        <div className="flex items-center gap-2">
          <div className="flex items-center gap-1.5 text-xs text-emerald-400 bg-emerald-900/20 border border-emerald-800/40 px-2.5 py-1 rounded-full">
            <span className="w-1.5 h-1.5 rounded-full bg-emerald-400 animate-pulse" />
            Live
          </div>
          <button
            onClick={fetchExecutions}
            className="p-2 text-slate-400 hover:text-white border border-slate-700 rounded-lg transition-colors"
          >
            <RefreshCw size={15} />
          </button>
        </div>
      </div>

      {/* Table */}
      <div className="bg-slate-900 border border-slate-800 rounded-xl overflow-hidden">
        {loading ? (
          <div className="flex items-center justify-center py-16">
            <Loader2 className="animate-spin text-indigo-400" size={28} />
          </div>
        ) : executions.length === 0 ? (
          <div className="text-center py-16">
            <p className="text-slate-500 text-sm">No executions yet. Trigger a job to get started.</p>
          </div>
        ) : (
          <table className="w-full">
            <thead>
              <tr className="border-b border-slate-800">
                {['#', 'Job', 'Worker', 'Status', 'Started At', 'Duration', 'Retries'].map(h => (
                  <th key={h} className="text-left text-slate-500 text-xs font-medium px-5 py-3 uppercase tracking-wide">
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/60">
              {executions.map(exec => (
                <ExecutionRow key={exec.id} exec={exec} />
              ))}
            </tbody>
          </table>
        )}
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-2">
          <button
            onClick={() => setPage(p => Math.max(0, p - 1))}
            disabled={page === 0}
            className="px-3 py-1.5 text-sm text-slate-400 hover:text-white border border-slate-700 rounded-lg disabled:opacity-40 transition-colors"
          >
            Prev
          </button>
          <span className="text-slate-500 text-sm">Page {page + 1} of {totalPages}</span>
          <button
            onClick={() => setPage(p => Math.min(totalPages - 1, p + 1))}
            disabled={page >= totalPages - 1}
            className="px-3 py-1.5 text-sm text-slate-400 hover:text-white border border-slate-700 rounded-lg disabled:opacity-40 transition-colors"
          >
            Next
          </button>
        </div>
      )}
    </div>
  );
}
