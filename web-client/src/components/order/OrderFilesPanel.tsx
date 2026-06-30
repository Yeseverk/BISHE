import type { DeliverableFile } from '../../lib/services';
import GlassCard from '../ui/GlassCard';

interface OrderFilesPanelProps {
  files: DeliverableFile[];
}

export default function OrderFilesPanel({ files }: OrderFilesPanelProps) {
  return (
    <GlassCard className="p-6">
      <h3 className="text-xl font-black text-white">交付资料</h3>
      <div className="mt-4 space-y-3">
        {files.length === 0 ? (
          <div className="rounded-2xl border border-white/[0.08] bg-white/[0.035] p-5 text-sm text-white/42">暂无交付资料</div>
        ) : (
          files.map((file) => (
            <div key={file.id} className="flex items-center justify-between rounded-2xl border border-white/[0.08] bg-white/[0.035] p-4">
              <div>
                <div className="font-bold text-white">{file.fileName}</div>
                <div className="mt-1 text-sm text-white/42">{file.stage} · {file.uploadedBy}</div>
              </div>
              <span className="badge">{file.fileType}</span>
            </div>
          ))
        )}
      </div>
    </GlassCard>
  );
}
