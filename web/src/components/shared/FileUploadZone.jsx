import React, { useState, useRef, useEffect } from 'react';
import { UploadCloud, File, AlertCircle, Loader2 } from 'lucide-react';
import { Progress } from '../ui/progress';

export default function FileUploadZone({ onFileSelect, accept = '.pdf,.png,.jpg,.jpeg', maxSizeMb = 10, isUploading = false }) {
  const [dragActive, setDragActive] = useState(false);
  const [file, setFile] = useState(null);
  const [error, setError] = useState(null);
  const inputRef = useRef(null);

  const [uploadProgress, setUploadProgress] = useState(10);
  const [loadingMessage, setLoadingMessage] = useState('Uploading...');

  useEffect(() => {
    if (!isUploading) {
      setUploadProgress(10);
      return;
    }

    const isPdf = file?.name?.toLowerCase().endsWith('.pdf');
    setLoadingMessage(isPdf ? 'Uploading PDF document...' : 'Uploading scan image...');

    const interval = setInterval(() => {
      setUploadProgress((prev) => {
        const next = prev + Math.floor(Math.random() * 8) + 2; // Increments by 2-9%
        if (next >= 98) {
          clearInterval(interval);
          return 98;
        }

        if (isPdf) {
          if (next < 35) setLoadingMessage('Uploading PDF document...');
          else if (next < 60) setLoadingMessage('Extracting text from PDF structures...');
          else if (next < 85) setLoadingMessage('Running clinical RAG text parser...');
          else setLoadingMessage('Finalizing structure parsing...');
        } else {
          if (next < 35) setLoadingMessage('Uploading scan image...');
          else if (next < 60) setLoadingMessage('Running layout OCR text extraction...');
          else if (next < 85) setLoadingMessage('Mapping biomarker ranges from scan...');
          else setLoadingMessage('Optimizing report structure...');
        }

        return next;
      });
    }, 200);

    return () => clearInterval(interval);
  }, [isUploading, file]);

  const handleDrag = (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (e.type === 'dragenter' || e.type === 'dragover') {
      setDragActive(true);
    } else if (e.type === 'dragleave') {
      setDragActive(false);
    }
  };

  const validateAndSetFile = (selectedFile) => {
    setError(null);
    if (!selectedFile) return;

    // Validate size
    if (selectedFile.size > maxSizeMb * 1024 * 1024) {
      setError(`File size exceeds limit of ${maxSizeMb}MB.`);
      return;
    }

    setFile(selectedFile);
    if (onFileSelect) {
      onFileSelect(selectedFile);
    }
  };

  const handleDrop = (e) => {
    e.preventDefault();
    e.stopPropagation();
    setDragActive(false);
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      validateAndSetFile(e.dataTransfer.files[0]);
    }
  };

  const handleChange = (e) => {
    e.preventDefault();
    if (e.target.files && e.target.files[0]) {
      validateAndSetFile(e.target.files[0]);
    }
  };

  const triggerInput = () => {
    inputRef.current.click();
  };

  return (
    <div className="w-full">
      <div
        onDragEnter={handleDrag}
        onDragOver={handleDrag}
        onDragLeave={handleDrag}
        onDrop={handleDrop}
        onClick={triggerInput}
        className={`relative flex flex-col items-center justify-center border-2 border-dashed p-8 rounded-2xl cursor-pointer transition-all duration-200 select-none ${
          dragActive
            ? 'border-teal-500 bg-teal-50/20 dark:bg-teal-950/10'
            : 'border-slate-200 hover:border-teal-500 dark:border-slate-800 dark:hover:border-teal-500 bg-slate-50/30 dark:bg-slate-900/10'
        }`}
      >
        <input
          ref={inputRef}
          type="file"
          className="hidden"
          accept={accept}
          onChange={handleChange}
          disabled={isUploading}
        />

        <div className="flex flex-col items-center text-center">
          <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-500 dark:text-slate-400 mb-4 shadow-inner">
            <UploadCloud className="w-6 h-6 text-teal-600 dark:text-teal-400" />
          </div>
          
          <h4 className="font-bold text-sm text-slate-800 dark:text-slate-200">
            Drag & drop report here, or <span className="text-teal-600 dark:text-teal-400 hover:underline">browse</span>
          </h4>
          <p className="text-xs text-slate-400 dark:text-slate-500 mt-1.5">
            Supports PDF, PNG, JPG, or JPEG (Max {maxSizeMb}MB)
          </p>
        </div>

        {file && (
          <div className="flex items-center gap-3 p-3 bg-card/60 text-card-foreground border border-border rounded-xl mt-6 w-full max-w-sm" onClick={(e) => e.stopPropagation()}>
            <File className="w-8 h-8 text-teal-600 dark:text-teal-400 shrink-0" />
            <div className="flex-1 min-w-0">
              <p className="text-xs font-semibold text-slate-800 dark:text-slate-250 truncate">{file.name}</p>
              <p className="text-[10px] text-slate-400 dark:text-slate-500">{(file.size / 1024 / 1024).toFixed(2)} MB</p>
            </div>
          </div>
        )}
      </div>

      {error && (
        <div className="flex items-center gap-1.5 p-3 rounded-lg border border-red-100 bg-red-50 text-red-700 dark:border-red-950/20 dark:bg-red-950/10 dark:text-red-400 mt-3 text-xs font-medium">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {isUploading && (
        <div className="space-y-2 mt-4 p-3 border border-teal-500/10 bg-teal-500/5 dark:bg-teal-500/5 rounded-xl">
          <div className="flex items-center justify-between text-xs font-bold text-slate-600 dark:text-slate-400">
            <span className="text-teal-650 dark:text-teal-400 flex items-center gap-1.5">
              <Loader2 className="w-3.5 h-3.5 animate-spin" />
              {loadingMessage}
            </span>
            <span className="font-mono text-teal-600 dark:text-teal-400">{uploadProgress}%</span>
          </div>
          <Progress value={uploadProgress} className="h-1.5 bg-slate-100 dark:bg-slate-800" />
        </div>
      )}
    </div>
  );
}
