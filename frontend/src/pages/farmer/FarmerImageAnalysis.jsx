import React, { useState } from 'react';
import { imageAnalysisService } from '../../services/imageAnalysisService';
import Alert from '../../components/Alert';
import { Camera, UploadCloud, ShieldAlert, Sparkles, Image as ImageIcon, AlertTriangle, BarChart3, FileDown } from 'lucide-react';

const FarmerImageAnalysis = () => {
  const [file, setFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState('');
  const [includeGradcam, setIncludeGradcam] = useState(true);
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');

  const handleFileChange = (e) => {
    const selectedFile = e.target.files[0];
    if (!selectedFile) return;

    if (!selectedFile.type.startsWith('image/')) {
      setError('Please select a valid image file (JPEG, PNG)');
      return;
    }

    if (selectedFile.size > 5 * 1024 * 1024) {
      setError('Image file size must be less than 5 MB');
      return;
    }

    setError('');
    setFile(selectedFile);
    setPreviewUrl(URL.createObjectURL(selectedFile));
    setResult(null);
  };

  const handleAnalyze = async (e) => {
    e.preventDefault();
    if (!file) {
      setError('Please select an image file to upload');
      return;
    }

    setError('');
    setLoading(true);

    try {
      const response = await imageAnalysisService.analyzeImage(file, { gradcam: includeGradcam });
      setResult(response);
    } catch (err) {
      setError(err.response?.data?.message || err.message || 'Failed to analyze crop image via MobileNetV2 AI model');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-4xl space-y-6">
      <div className="bg-gradient-to-r from-purple-950/70 to-slate-900/80 p-6 rounded-3xl border border-purple-900/50">
        <h2 className="text-2xl font-bold text-white flex items-center gap-2">
          <Camera className="w-6 h-6 text-purple-400" /> PyTorch Crop Disease Neural Scanner
        </h2>
        <p className="text-slate-300 text-sm mt-1">Upload a leaf or foliage photo to perform real-time MobileNetV2 image classification</p>
      </div>

      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <form onSubmit={handleAnalyze} className="bg-slate-900/80 p-6 rounded-2xl border border-slate-800 space-y-4">
          <label className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-2">Upload Plant Image</label>

          <div className="border-2 border-dashed border-slate-800 hover:border-emerald-500/50 rounded-2xl p-6 text-center cursor-pointer transition-all bg-slate-950/60 relative">
            <input
              type="file"
              accept="image/*"
              onChange={handleFileChange}
              className="absolute inset-0 opacity-0 cursor-pointer w-full h-full"
            />
            {previewUrl ? (
              <div className="space-y-2">
                <img src={previewUrl} alt="Crop Preview" className="max-h-48 rounded-xl mx-auto shadow-md object-cover" />
                <p className="text-xs text-slate-400 font-medium truncate">{file?.name}</p>
              </div>
            ) : (
              <div className="space-y-2 py-4">
                <UploadCloud className="w-10 h-10 text-emerald-400 mx-auto" />
                <p className="text-sm font-semibold text-white">Click or drag image file here</p>
                <p className="text-xs text-slate-500">Supports JPG, PNG up to 5MB</p>
              </div>
            )}
          </div>

          <label className="flex items-center gap-2.5 text-xs text-slate-300 cursor-pointer select-none bg-slate-950/60 border border-slate-800 rounded-xl px-3.5 py-2.5">
            <input
              type="checkbox"
              checked={includeGradcam}
              onChange={(e) => setIncludeGradcam(e.target.checked)}
              className="rounded border-slate-700 bg-slate-900 text-emerald-500 focus:ring-emerald-500"
            />
            <span>Generate Grad-CAM Attention Heatmap (highlights infected leaf regions)</span>
          </label>

          <button
            type="submit"
            disabled={!file || loading}
            className="w-full flex justify-center items-center gap-2 py-3 px-4 border border-transparent rounded-xl text-sm font-semibold text-slate-950 bg-gradient-to-r from-emerald-500 to-teal-400 hover:from-emerald-400 hover:to-teal-300 shadow-lg shadow-emerald-950 transition-all disabled:opacity-50"
          >
            {loading ? 'Running PyTorch MobileNetV2 Inference...' : <><span>Run Neural Analysis</span><Sparkles className="w-4 h-4" /></>}
          </button>
        </form>

        <div>
          {result ? (
            <div className="bg-slate-900/90 rounded-2xl p-6 border border-emerald-500/40 shadow-xl space-y-4">
              {result.lowConfidence && (
                <div className="flex items-start gap-2.5 rounded-xl border border-amber-500/50 bg-amber-950/40 p-3 text-xs text-amber-200">
                  <AlertTriangle className="w-4 h-4 text-amber-400 shrink-0 mt-0.5" />
                  <div>
                    <p className="font-semibold text-amber-300">Low Confidence Prediction</p>
                    <p className="text-amber-200/80 mt-0.5">
                      Top confidence is below 60%. Retake a sharper close-up leaf photo in good lighting or consult an agricultural expert.
                    </p>
                  </div>
                </div>
              )}

              {(previewUrl || result.heatmapBase64) && (
                <div className={`grid gap-3 ${previewUrl && result.heatmapBase64 ? 'grid-cols-1 sm:grid-cols-2' : 'grid-cols-1'}`}>
                  {previewUrl && (
                    <div className="rounded-xl overflow-hidden border border-slate-800 bg-slate-950 p-2">
                      <p className="text-[10px] font-semibold uppercase tracking-wider text-slate-400 mb-1.5">Original Leaf</p>
                      <img src={previewUrl} alt="Analyzed Leaf" className="w-full max-h-44 object-cover rounded-lg" />
                    </div>
                  )}
                  {result.heatmapBase64 && (
                    <div className="rounded-xl overflow-hidden border border-purple-800/50 bg-slate-950 p-2">
                      <p className="text-[10px] font-semibold uppercase tracking-wider text-purple-300 mb-1.5">Grad-CAM Attention</p>
                      <img
                        src={`data:image/png;base64,${result.heatmapBase64}`}
                        alt="Grad-CAM Attention Heatmap"
                        className="w-full max-h-44 object-cover rounded-lg"
                      />
                    </div>
                  )}
                </div>
              )}

              <div className="flex items-center justify-between border-b border-slate-800 pb-4">
                <div>
                  <span className="text-xs font-semibold text-purple-400 uppercase tracking-wider">Detected Condition</span>
                  <h3 className="text-xl font-bold text-white mt-1">
                    {result.disease?.replace(/_/g, ' ')}
                  </h3>
                </div>
                {result.confidence != null && (
                  <span className={`px-3 py-1 border rounded-full font-bold text-xs ${
                    result.lowConfidence
                      ? 'bg-amber-950 text-amber-300 border-amber-700/60'
                      : 'bg-emerald-950 text-emerald-400 border-emerald-800/60'
                  }`}>
                    {Number(result.confidence).toFixed(1)}% Confidence
                  </span>
                )}
              </div>

              {Array.isArray(result.topPredictions) && result.topPredictions.length > 0 && (
                <div className="space-y-2">
                  <h4 className="font-semibold text-slate-300 text-xs uppercase flex items-center gap-1.5">
                    <BarChart3 className="w-4 h-4 text-purple-400" /> Top-3 Differential Predictions
                  </h4>
                  <div className="space-y-2 bg-slate-950/70 p-3 rounded-xl border border-slate-800">
                    {result.topPredictions.map((pred, idx) => (
                      <div key={pred.disease + idx} className="space-y-1">
                        <div className="flex items-center justify-between text-xs">
                          <span className="text-slate-200 font-medium truncate pr-2">
                            {idx + 1}. {pred.disease?.replace(/_/g, ' ')}
                          </span>
                          <span className="text-slate-400 font-semibold shrink-0">
                            {Number(pred.confidence).toFixed(1)}%
                          </span>
                        </div>
                        <div className="h-1.5 w-full rounded-full bg-slate-800 overflow-hidden">
                          <div
                            className={`h-full rounded-full ${idx === 0 ? 'bg-emerald-400' : 'bg-purple-400/70'}`}
                            style={{ width: `${Math.min(100, Math.max(0, Number(pred.confidence) || 0))}%` }}
                          />
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <div>
                <h4 className="font-semibold text-slate-300 text-xs uppercase mb-1 flex items-center gap-1.5">
                  <ShieldAlert className="w-4 h-4 text-emerald-400" /> Recommended Remedy & Action Plan
                </h4>
                <p className="text-xs text-slate-300 bg-slate-950/80 p-3.5 rounded-xl border border-slate-800 leading-relaxed">
                  {result.recommendation}
                </p>
              </div>

              {result.id && (
                <button
                  type="button"
                  onClick={() => imageAnalysisService.downloadReport(result.id)}
                  className="w-full inline-flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl bg-emerald-500/15 hover:bg-emerald-500/25 text-emerald-300 border border-emerald-700/50 text-xs font-semibold transition-colors"
                >
                  <FileDown className="w-4 h-4" />
                  <span>Download Diagnosis PDF Report</span>
                </button>
              )}
            </div>
          ) : (
            <div className="h-full bg-slate-900/40 rounded-2xl border border-dashed border-slate-800 p-8 flex flex-col items-center justify-center text-center">
              <ImageIcon className="w-12 h-12 text-slate-700 mb-3" />
              <h4 className="text-base font-semibold text-white">No Image Analyzed Yet</h4>
              <p className="text-xs text-slate-400 mt-1 max-w-xs">
                Select a crop leaf photo on the left and click 'Run Neural Analysis' to get instant diagnosis.
              </p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default FarmerImageAnalysis;

