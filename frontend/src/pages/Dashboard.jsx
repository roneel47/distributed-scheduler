import React, { useState, useCallback } from 'react';
import {
  Briefcase, CheckCircle2, XCircle, Loader2,
  Server, Activity, Clock, TrendingUp
} from 'lucide-react';
import { dashboardApi } from '../utils/api';
import { usePolling } from '../hooks/usePolling';
import { useWebSocket } from '../hooks/useWebSocket';
import StatusBadge from '../components/StatusBadge';

function StatCard({ icon: Icon, label, value, sub, color = 'indigo' }) {
  const colors = {
    indigo:  'text-indigo-400 bg-indigo-900/30',
    emerald: 'text-emerald-400 bg-emerald-900/30',
    red:     'text-red-400 bg-red-900/30',
    blue:    'text-blue-400 bg-blue-900/30',
    amber:   'text-amber-400 bg-amber-900/30',
  };
  return (
    <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
      <div className="flex items-start justify-between">
        <div>
          <p className="text-slate-500 text-sm">{label}</p>
          <p className="text-white text-3xl font-bold mt-1">{value ?? '—'}</p>
          {sub && <p className="text-slate-500 text-xs mt-1">{sub}</p>}
        </div>
        <div className={`p-2.5 rounded-lg ${colors[color]}`}>
          <Icon size={20} className={colors[color].split(' ')[0]} />
        </div>
      </div>
    </div>
  );
}

function fmtTime(ts) {
  if (!ts) return '—';
  return new Date(ts).toLocaleTimeString();
}

function fmtDuration(ms) {
  if (!ms) return '—';
  if (ms < 1000) return `${ms}ms`;
  return `${(ms / 1000).toFixed(1)}s`;
}

export default function Dashboard() {
  const [stats, setStats] = useState(null);

  const fetchStats = useCallback(async () => {
    try {
      const res = await dashboardApi.getStats();
      setStats(res.data);
    } catch (e) {
      console.error('Dashboard stats fetch failed:', e.message);
    }
  }, []);

  // Poll every 5 seconds
  usePolling(fetchStats, 5000);

  // Live updates via WebSocket
  useWebSocket('/topic/execution_update', () => fetchStats());

  if (!stats) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="animate-spin text-indigo-400" size={32} />
      </div>
    );
  }

  return (
    <div className="p-6 space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-white text-2xl font-bold">Dashboard</h1>
          <p className="text-slate-500 text-sm mt-0.5">Real-time system overview</p>
        </div>
        <div className="flex items-center gap-2 text-xs text-emerald-400">
          <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
          Live
        </div>
      </div>

      {/* Stats Grid */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard icon={Briefcase}    label="Total Jobs"          value={stats.totalJobs}          sub={`${stats.activeJobs} active`}    color="indigo" />
        <StatCard icon={CheckCircle2} label="Successful Runs"     value={stats.successExecutions}  sub="all time"                         color="emerald" />
        <StatCard icon={XCircle}      label="Failed Runs"         value={stats.failedExecutions}   sub="all time"                         color="red" />
        <StatCard icon={Activity}     label="Currently Running"   value={stats.runningExecutions}  sub={`${stats.totalExecutions} total`} color="blue" />
      </div>

      {/* Worker Stats */}
      <div className="grid grid-cols-3 gap-4">
        <StatCard icon={Server}     label="Online Workers"  value={stats.onlineWorkers}  color="emerald" />
        <StatCard icon={TrendingUp} label="Busy Workers"    value={stats.busyWorkers}    color="blue" />
        <StatCard icon={Clock}      label="Offline Workers" value={stats.offlineWorkers} color="red" />
      </div>

      {/* Recent Executions */}
      <div className="bg-slate-900 border border-slate-800 rounded-xl">
        <div className="px-5 py-4 border-b border-slate-800">
          <h2 className="text-white font-semibold text-sm">Recent Executions</h2>
        </div>
        <div className="divide-y divide-slate-800">
          {(stats.recentExecutions || []).length === 0 && (
            <p className="text-slate-500 text-sm text-center py-8">No executions yet. Start a job!</p>
          )}
          {(stats.recentExecutions || []).map(exec => (
            <div key={exec.id} className="flex items-center justify-between px-5 py-3">
              <div className="flex items-center gap-3">
                <StatusBadge status={exec.status} />
                <div>
                  <p className="text-white text-sm font-medium">{exec.jobName}</p>
                  <p className="text-slate-500 text-xs font-mono">{exec.workerId}</p>
                </div>
              </div>
              <div className="text-right">
                <p className="text-slate-400 text-xs">{fmtTime(exec.startTime)}</p>
                <p className="text-slate-600 text-xs">{fmtDuration(exec.durationMs)}</p>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
