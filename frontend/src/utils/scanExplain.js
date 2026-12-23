import { formatPercent } from './formatters';

/**
 * Builds a plain-language, farmer-friendly explanation from scan fields.
 * Always ends with a reminder to confirm with a local agriculture expert.
 */
export function buildPlainScanExplanation(scan, t, lang = 'en') {
  if (!scan) return '';
  const diseaseLabel = (scan.disease || '').replace(/_+/g, ' ').trim();
  const confidenceText = scan.confidence != null ? formatPercent(scan.confidence, lang) : '--';
  const cropPart = scan.selectedCrop
    ? t('analysis.explainCropPart', { crop: scan.selectedCrop })
    : t('analysis.explainAnyCrop');

  const cautionPart = scan.lowConfidence
    ? t('analysis.explainLowConf')
    : t('analysis.explainNormalConf');

  const remedyText = scan.recommendation ? `${scan.recommendation}` : '';
  const disclaimer = t('analysis.explainDisclaimer');

  return [
    t('analysis.explainIntro', {
      cropPart,
      disease: diseaseLabel,
      confidence: confidenceText,
    }),
    cautionPart,
    remedyText,
    disclaimer,
  ]
    .filter(Boolean)
    .join(' ');
}
