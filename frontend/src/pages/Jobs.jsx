import React, { useState, useCallback } from 'react';
import {
  Plus, Play, Pause, Trash2, Edit2, Zap, Loader2,
  RefreshCw, ChevronRight
} from 'lucide-react';
import { jobsApi } from '../utils/api';
import { usePolling } from '../hooks/usePolling';
import StatusBadge from '../components/StatusBadge';
import JobFormModal from '../components/JobFormModal';
import toast from 'react-hot-toast';

const JOB_TYPE_COLORS = {
  API:    'text-blue-400 bg-blue-900/20 border-blue-800/50',
  SQL:    'text-amber-400 bg-amber-900/20 border-amber-800/50',
  SCRIPT: 'text-purple-400 bg-purple-900/20 border-purple-800/50',
};

export default function Jobs() {
  const [jobs, setJobs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [editJob, setEditJob] = useState(null);
  const [triggering, setTriggering] = useState({});

  const fetchJobs = useCallback(async () => {
    try {
      const res = await jobsApi.getAll();
      setJobs(res.data || []);
    } catch (e) {
      toast.error('Failed to load jobs: ' + e.message);
    } finally {
      setLoading(false);
    }
  }, []);

  usePolling(fetchJobs, 8000);

  const handleCreate = async (form) => {
    await jobsApi.create(form);
    toast.success('Job created!');
    fetchJobs();
  };

  const handleUpdate = async (form) => {
    await jobsApi.update(editJob.id, form);
    toast.success('Job updated!');
    fetchJobs();
  };

  const handleDelete = async (job) => {
    if (!window.confirm(`Delete job "${job.name}"? All executions will be removed.`)) return;
    try {
      await jobsApi.delete(job.id);
      toast.success('Job deleted');
      fetchJobs();
    } catch (e) {
      toast.error(e.message);
    }
  };

  const handleToggle = async (job) => {
    try {
      await jobsApi.toggle(job.id);
      toast.success(`Job ${job.status === 'ACTIVE' ? 'paused' : 'activated'}`);
      fetchJobs();
    } catch (e) {
      toast.error(e.message);
    }
  };

  const handleTrigger = async (job) => {
    setTriggering(t => ({ ...t, [job.id]: true }));
    try {
      await jobsApi.trigger(job.id);
      toast.success(`Job "${job.name}" triggered!`);
      setTimeout(fetchJobs, 1000);
    } catch (e) {
      toast.error(e.message);
    } finally {
      setTriggering(t => ({ ...t, [job.id]: false }));
    }
  };

  return (
    <div className="p-6 space-y-5">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-white text-2xl font-bold">Jobs</h1>
          <p className="text-slate-500 text-sm mt-0.5">{jobs.length} job{jobs.length !== 1 ? 's' : ''} configured</p>
        </div>
        <div className="flex items-center gap-2">
          <button
            onClick={fetchJobs}
            className="p-2 text-slate-400 hover:text-white border border-slate-700 rounded-lg transition-colors"
          >
            <RefreshCw size={15} />
          </button>
          <button
            onClick={() => { setEditJob(null); setShowModal(true); }}
            className="flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white text-sm font-medium rounded-lg transition-colors"
          >
            <Plus size={15} /> New Job
          </button>
        </div>
      </div>

      {/* Table */}
      <div className="bg-slate-900 border border-slate-800 rounded-xl overflow-hidden">
        {loading ? (
          <div className="flex items-center justify-center py-16">
            <Loader2 className="animate-spin text-indigo-400" size={28} />
          </div>
        ) : jobs.length === 0 ? (
          <div className="text-center py-16">
            <p className="text-slate-500 text-sm">No jobs yet.</p>
            <button
              onClick={() => { setEditJob(null); setShowModal(true); }}
              className="mt-3 text-indigo-400 text-sm hover:text-indigo-300"
            >
              Create your first job →
            </button>
          </div>
        ) : (
          <table className="w-full">
            <thead>
              <tr className="border-b border-slate-800">
                {['Name', 'Type', 'Cron', 'Priority', 'Status', 'Actions'].map(h => (
                  <th key={h} className="text-left text-slate-500 text-xs font-medium px-5 py-3 uppercase tracking-wide">
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/60">
              {jobs.map(job => (
                <tr key={job.id} className="hover:bg-slate-800/30 transition-colors group">
                  <td className="px-5 py-3.5">
                    <p className="text-white text-sm font-medium">{job.name}</p>
                    <p className="text-slate-600 text-xs">id: {job.id}</p>
                  </td>
                  <td className="px-5 py-3.5">
                    <span className={`text-xs font-mono font-medium px-2 py-0.5 rounded border ${JOB_TYPE_COLORS[job.jobType] || 'text-slate-400 bg-slate-800 border-slate-700'}`}>
                      {job.jobType}
                    </span>
                  </td>
                  <td className="px-5 py-3.5">
                    <code className="text-slate-400 text-xs font-mono bg-slate-800 px-2 py-0.5 rounded">
                      {job.cronExpression}
                    </code>
                  </td>
                  <td className="px-5 py-3.5">
                    <div className="flex items-center gap-1">
                      {Array.from({ length: 10 }, (_, i) => (
                        <div
                          key={i}
                          className={`h-1.5 w-1.5 rounded-full ${i < job.priority ? 'bg-indigo-400' : 'bg-slate-700'}`}
                        />
                      ))}
                      <span className="text-slate-500 text-xs ml-1">{job.priority}</span>
                    </div>
                  </td>
                  <td className="px-5 py-3.5">
                    <StatusBadge status={job.status} />
                  </td>
                  <td className="px-5 py-3.5">
                    <div className="flex items-center gap-1 opacity-0 group-hover:opacity-100 transition-opacity">
                      {/* Trigger now */}
                      <button
                        onClick={() => handleTrigger(job)}
                        disabled={triggering[job.id]}
                        title="Run now"
                        className="p-1.5 text-emerald-400 hover:text-emerald-300 hover:bg-emerald-900/30 rounded-lg transition-colors"
                      >
                        {triggering[job.id]
                          ? <Loader2 size={14} className="animate-spin" />
                          : <Zap size={14} />}
                      </button>
                      {/* Toggle active */}
                      <button
                        onClick={() => handleToggle(job)}
                        title={job.status === 'ACTIVE' ? 'Pause' : 'Activate'}
                        className="p-1.5 text-amber-400 hover:text-amber-300 hover:bg-amber-900/30 rounded-lg transition-colors"
                      >
                        {job.status === 'ACTIVE' ? <Pause size={14} /> : <Play size={14} />}
                      </button>
                      {/* Edit */}
                      <button
                        onClick={() => { setEditJob(job); setShowModal(true); }}
                        title="Edit"
                        className="p-1.5 text-slate-400 hover:text-white hover:bg-slate-700 rounded-lg transition-colors"
                      >
                        <Edit2 size={14} />
                      </button>
                      {/* Delete */}
                      <button
                        onClick={() => handleDelete(job)}
                        title="Delete"
                        className="p-1.5 text-red-400 hover:text-red-300 hover:bg-red-900/30 rounded-lg transition-colors"
                      >
                        <Trash2 size={14} />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {/* Modal */}
      {showModal && (
        <JobFormModal
          job={editJob}
          onClose={() => { setShowModal(false); setEditJob(null); }}
          onSave={editJob ? handleUpdate : handleCreate}
        />
      )}
    </div>
  );
}
