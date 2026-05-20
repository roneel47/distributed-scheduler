import React, { useState, useCallback } from 'react';
import { Server, Loader2, RefreshCw, CheckCircle2, XCircle, Activity } from 'lucide-react';
import { workersApi } from '../utils/api';
import { usePolling } from '../hooks/usePolling';
import StatusBadge from '../components/StatusBadge';

function fmtDt(ts) {
  if (!ts) return '—';
  return new Date(ts).toLocaleTimeString();
}

function fmtDuration(start) {
  if (!start) return '—';
  const ms = Date.now() - new Date(start).getTime();
  const h  = Math.floor(ms / 3600000);
  const m  = Math.floor((ms % 3600000) / 60000);
  const s  = Math.floor((ms % 60000)  / 1000);
  if (h > 0) return `${h}h ${m}m`;
  if (m > 0) return `${m}m ${s}s`;
  return `${s}s`;
}

export default function Workers() {
  const [workers, setWorkers] = useState([]);
  const [loading, setLoading] = useState(true);

  const fetchWorkers = useCallback(async () => {
    try {
      const res = await workersApi.getAll();
      setWorkers(res.data || []);
    } catch (e) {
      console.error(e.message);
    } finally {
      setLoading(false);
    }
  }, []);

  usePolling(fetchWorkers, 3000);

  const online  = workers.filter(w => w.status === 'ONLINE').length;
  const busy    = workers.filter(w => w.status === 'BUSY').length;
  const offline = workers.filter(w => w.status === 'OFFLINE').length;
  const total   = workers.reduce((a, w) => a + w.jobsProcessed, 0);

  return (
    <div className="p-6 space-y-5">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-white text-2xl font-bold">Workers</h1>
          <p className="text-slate-500 text-sm mt-0.5">{workers.length} worker threads in pool</p>
        </div>
        <button
          onClick={fetchWorkers}
          className="p-2 text-slate-400 hover:text-white border border-slate-700 rounded-lg transition-colors"
        >
          <RefreshCw size={15} />
        </button>
      </div>

      {/* Summary */}
      <div className="grid grid-cols-4 gap-4">
        {[
          { label: 'Online',     value: online,  color: 'text-emerald-400', Icon: CheckCircle2 },
          { label: 'Busy',       value: busy,    color: 'text-blue-400',    Icon: Activity },
          { label: 'Offline',    value: offline, color: 'text-red-400',     Icon: XCircle },
          { label: 'Jobs Done',  value: total,   color: 'text-slate-300',   Icon: Server },
        ].map(({ label, value, color, Icon }) => (
          <div key={label} className="bg-slate-900 border border-slate-800 rounded-xl p-4 flex items-center gap-3">
            <Icon size={18} className={color} />
            <div>
              <p className={`text-2xl font-bold ${color}`}>{value}</p>
              <p className="text-slate-500 text-xs">{label}</p>
            </div>
          </div>
        ))}
      </div>

      {/* Worker Cards */}
      {loading ? (
        <div className="flex items-center justify-center py-16">
          <Loader2 className="animate-spin text-indigo-400" size={28} />
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {workers.map(worker => (
            <div
              key={worker.id}
              className={`bg-slate-900 border rounded-xl p-5 space-y-4 ${
                worker.status === 'BUSY'    ? 'border-blue-700/50' :
                worker.status === 'ONLINE'  ? 'border-emerald-800/50' :
                                              'border-slate-800'
              }`}
            >
              {/* Worker ID + status */}
              <div className="flex items-start justify-between">
                <div className="flex items-center gap-2">
                  <div className={`p-2 rounded-lg ${
                    worker.status === 'BUSY'    ? 'bg-blue-900/40' :
                    worker.status === 'ONLINE'  ? 'bg-emerald-900/40' :
                                                  'bg-slate-800'
                  }`}>
                    <Server size={14} className={
                      worker.status === 'BUSY'    ? 'text-blue-400' :
                      worker.status === 'ONLINE'  ? 'text-emerald-400' :
                                                    'text-slate-500'
                    } />
                  </div>
                  <div>
                    <p className="text-white text-sm font-mono font-medium">{worker.id}</p>
                    <p className="text-slate-600 text-xs">
                      Up {fmtDuration(worker.startedAt)}
                    </p>
                  </div>
                </div>
                <StatusBadge status={worker.status} />
              </div>

              {/* Metrics */}
              <div className="grid grid-cols-2 gap-3">
                <div className="bg-slate-800/60 rounded-lg p-3">
                  <p className="text-emerald-400 text-lg font-bold">{worker.jobsProcessed}</p>
                  <p className="text-slate-500 text-xs">Jobs Done</p>
                </div>
                <div className="bg-slate-800/60 rounded-lg p-3">
                  <p className={`text-lg font-bold ${worker.jobsFailed > 0 ? 'text-red-400' : 'text-slate-400'}`}>
                    {worker.jobsFailed}
                  </p>
                  <p className="text-slate-500 text-xs">Failures</p>
                </div>
              </div>

              {/* Current Job */}
              {worker.currentJobId && (
                <div className="bg-blue-900/20 border border-blue-800/40 rounded-lg p-2.5">
                  <p className="text-blue-400 text-xs font-medium">
                    Executing Job #{worker.currentJobId}
                  </p>
                </div>
              )}

              {/* Heartbeat */}
              <p className="text-slate-600 text-xs">
                Heartbeat: {fmtDt(worker.lastHeartbeat)}
              </p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
