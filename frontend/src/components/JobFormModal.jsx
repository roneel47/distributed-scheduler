import React, { useState, useEffect } from 'react';
import { X } from 'lucide-react';

const DEFAULTS = {
  name: '',
  jobType: 'API',
  cronExpression: '*/10 * * * * *',
  payload: '{"url":"https://httpbin.org/get","method":"GET"}',
  status: 'ACTIVE',
  maxRetries: 3,
  retryDelayMs: 5000,
  priority: 5,
};

const JOB_TYPE_PAYLOADS = {
  API:    '{\n  "url": "https://httpbin.org/get",\n  "method": "GET",\n  "headers": {}\n}',
  SQL:    '{\n  "query": "SELECT COUNT(*) FROM jobs;"\n}',
  SCRIPT: '{\n  "command": "echo \'Hello World\'"\n}',
};

export default function JobFormModal({ job, onClose, onSave }) {
  const [form, setForm] = useState(DEFAULTS);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (job) {
      setForm({
        name:           job.name           || '',
        jobType:        job.jobType        || 'API',
        cronExpression: job.cronExpression || '*/10 * * * * *',
        payload:        job.payload        || '',
        status:         job.status         || 'ACTIVE',
        maxRetries:     job.maxRetries     ?? 3,
        retryDelayMs:   job.retryDelayMs   ?? 5000,
        priority:       job.priority       ?? 5,
      });
    }
  }, [job]);

  const set = (field) => (e) => {
    const val = e.target.type === 'number' ? Number(e.target.value) : e.target.value;
    setForm(f => ({ ...f, [field]: val }));
    if (field === 'jobType') {
      setForm(f => ({ ...f, jobType: val, payload: JOB_TYPE_PAYLOADS[val] || '' }));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await onSave(form);
      onClose();
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/70 backdrop-blur-sm flex items-center justify-center z-50 p-4">
      <div className="bg-slate-900 border border-slate-700 rounded-xl w-full max-w-2xl shadow-2xl">
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-slate-800">
          <h2 className="text-white font-semibold">{job ? 'Edit Job' : 'Create New Job'}</h2>
          <button onClick={onClose} className="text-slate-500 hover:text-white transition-colors">
            <X size={18} />
          </button>
        </div>

        {/* Form */}
        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {error && (
            <div className="bg-red-900/30 border border-red-700/50 text-red-300 text-sm px-4 py-2 rounded-lg">
              {error}
            </div>
          )}

          {/* Name */}
          <div>
            <label className="block text-slate-400 text-sm mb-1.5">Job Name *</label>
            <input
              required
              value={form.name}
              onChange={set('name')}
              placeholder="e.g. Health Check API"
              className="w-full bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-white text-sm placeholder-slate-500 focus:outline-none focus:border-indigo-500"
            />
          </div>

          {/* Type + Status */}
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-slate-400 text-sm mb-1.5">Job Type *</label>
              <select
                value={form.jobType}
                onChange={set('jobType')}
                className="w-full bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-white text-sm focus:outline-none focus:border-indigo-500"
              >
                <option value="API">API</option>
                <option value="SQL">SQL</option>
                <option value="SCRIPT">SCRIPT</option>
              </select>
            </div>
            <div>
              <label className="block text-slate-400 text-sm mb-1.5">Status</label>
              <select
                value={form.status}
                onChange={set('status')}
                className="w-full bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-white text-sm focus:outline-none focus:border-indigo-500"
              >
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
              </select>
            </div>
          </div>

          {/* Cron */}
          <div>
            <label className="block text-slate-400 text-sm mb-1.5">
              Cron Expression *
              <span className="ml-2 text-slate-600 text-xs font-mono">sec min hr dom mon dow</span>
            </label>
            <input
              required
              value={form.cronExpression}
              onChange={set('cronExpression')}
              placeholder="*/10 * * * * *"
              className="w-full bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-white text-sm font-mono placeholder-slate-500 focus:outline-none focus:border-indigo-500"
            />
            <p className="text-slate-600 text-xs mt-1">
              Examples: <span className="text-slate-500 font-mono">*/10 * * * * *</span> (every 10s) &nbsp;
              <span className="text-slate-500 font-mono">0 */5 * * * *</span> (every 5min)
            </p>
          </div>

          {/* Payload */}
          <div>
            <label className="block text-slate-400 text-sm mb-1.5">Payload (JSON)</label>
            <textarea
              rows={5}
              value={form.payload}
              onChange={set('payload')}
              className="w-full bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-white text-sm font-mono placeholder-slate-500 focus:outline-none focus:border-indigo-500 resize-none"
            />
          </div>

          {/* Retries + Delay + Priority */}
          <div className="grid grid-cols-3 gap-4">
            <div>
              <label className="block text-slate-400 text-sm mb-1.5">Max Retries</label>
              <input
                type="number" min={0} max={10}
                value={form.maxRetries}
                onChange={set('maxRetries')}
                className="w-full bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-white text-sm focus:outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label className="block text-slate-400 text-sm mb-1.5">Retry Delay (ms)</label>
              <input
                type="number" min={1000}
                value={form.retryDelayMs}
                onChange={set('retryDelayMs')}
                className="w-full bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-white text-sm focus:outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label className="block text-slate-400 text-sm mb-1.5">Priority (1-10)</label>
              <input
                type="number" min={1} max={10}
                value={form.priority}
                onChange={set('priority')}
                className="w-full bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-white text-sm focus:outline-none focus:border-indigo-500"
              />
            </div>
          </div>

          {/* Actions */}
          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 text-sm text-slate-400 hover:text-white transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={loading}
              className="px-5 py-2 bg-indigo-600 hover:bg-indigo-500 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-60"
            >
              {loading ? 'Saving...' : job ? 'Update Job' : 'Create Job'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
