import React from 'react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, act } from '@testing-library/react';
import FarmerAssistant from '../pages/farmer/FarmerAssistant';
import FarmerQueries from '../pages/farmer/FarmerQueries';
import { assistantService } from '../services/assistantService';
import { expertService } from '../services/expertService';
import i18n from '../i18n';
import {
  resolveSpeechLocale,
  isSpeechRecognitionSupported,
  isSpeechSynthesisSupported,
} from '../utils/speech';

vi.mock('../services/assistantService', () => ({
  assistantService: {
    getConversations: vi.fn(),
    getMessages: vi.fn(),
    askQuestion: vi.fn(),
  },
}));

vi.mock('../services/expertService', () => ({
  expertService: {
    getMyQueries: vi.fn(),
    createQuery: vi.fn(),
  },
}));

describe('Phase D: Web Speech API voice input & read-aloud', () => {
  const originalSpeechRec = window.SpeechRecognition;
  const originalWebkitSpeechRec = window.webkitSpeechRecognition;
  const originalSpeechSynth = window.speechSynthesis;
  const originalUtterance = window.SpeechSynthesisUtterance;

  beforeEach(async () => {
    vi.resetAllMocks();
    await i18n.changeLanguage('en');
    Element.prototype.scrollIntoView = vi.fn();
    assistantService.getConversations.mockResolvedValue([{ id: 1, title: 'Soil Advice' }]);
    assistantService.getMessages.mockResolvedValue([
      { id: 10, sender: 'ASSISTANT', messageText: 'Maintain soil pH between 6.0 and 7.0.' },
    ]);
    expertService.getMyQueries.mockResolvedValue({
      content: [
        {
          id: 3,
          question: 'Yellow spots on tomato leaves?',
          response: 'Remove lower affected leaves and apply copper oxychloride.',
          status: 'ANSWERED',
          createdAt: '2026-12-13T10:00:00',
          updatedAt: '2026-12-13T12:00:00',
          expert: { name: 'Dr. Rao' },
        },
      ],
      totalElements: 1,
      totalPages: 1,
      size: 10,
    });
  });

  afterEach(() => {
    window.SpeechRecognition = originalSpeechRec;
    window.webkitSpeechRecognition = originalWebkitSpeechRec;
    window.speechSynthesis = originalSpeechSynth;
    window.SpeechSynthesisUtterance = originalUtterance;
  });

  it('maps UI languages to Indian Web Speech locales', () => {
    expect(resolveSpeechLocale('en')).toBe('en-IN');
    expect(resolveSpeechLocale('hi')).toBe('hi-IN');
    expect(resolveSpeechLocale('te')).toBe('te-IN');
  });

  it('shows disabled fallback buttons cleanly when Web Speech API is unavailable', async () => {
    delete window.SpeechRecognition;
    delete window.webkitSpeechRecognition;
    delete window.speechSynthesis;
    delete window.SpeechSynthesisUtterance;

    expect(isSpeechRecognitionSupported()).toBe(false);
    expect(isSpeechSynthesisSupported()).toBe(false);

    render(<FarmerAssistant />);
    const micBtn = await screen.findByRole('button', { name: /voice input is not supported/i });
    expect(micBtn).toBeDisabled();

    const ttsBtn = await screen.findByRole('button', { name: /read-aloud is not supported/i });
    expect(ttsBtn).toBeDisabled();
  });

  it('populates assistant input from SpeechRecognition in Telugu and speaks assistant answer', async () => {
    await i18n.changeLanguage('te');
    let latestInstance = null;
    class MockSpeechRecognition {
      constructor() {
        latestInstance = this;
        this.start = vi.fn();
        this.stop = vi.fn();
      }
    }
    window.SpeechRecognition = MockSpeechRecognition;
    const speakMock = vi.fn();
    const cancelMock = vi.fn();
    window.speechSynthesis = {
      speak: speakMock,
      cancel: cancelMock,
      getVoices: () => [{ lang: 'te-IN', name: 'Telugu India' }],
    };
    class MockUtterance {
      constructor(text) {
        this.text = text;
      }
    }
    window.SpeechSynthesisUtterance = MockUtterance;

    render(<FarmerAssistant />);

    const micBtn = await screen.findByRole('button', { name: /ప్రస్తుత భాషలో మాట్లాడండి/i });
    fireEvent.click(micBtn);
    expect(latestInstance.lang).toBe('te-IN');
    expect(latestInstance.start).toHaveBeenCalledTimes(1);

    await act(async () => {
      latestInstance.onresult({
        results: [[{ transcript: 'వరి ఆకుల పసుపు రంగుకు పరిష్కారం' }]],
      });
      latestInstance.onend();
    });

    const input = screen.getByPlaceholderText(/AI సహాయకుడిని/i);
    expect(input.value).toBe('వరి ఆకుల పసుపు రంగుకు పరిష్కారం');

    const readAloudBtn = await screen.findByRole('button', { name: /చదివి వినిపించండి/i });
    fireEvent.click(readAloudBtn);
    expect(cancelMock).toHaveBeenCalledTimes(1);
    expect(speakMock).toHaveBeenCalledTimes(1);
  });

  it('supports Hindi voice input and expert-answer read-aloud on FarmerQueries', async () => {
    await i18n.changeLanguage('hi');
    let recInstance = null;
    class MockSpeechRecognition {
      constructor() {
        recInstance = this;
        this.start = vi.fn();
        this.stop = vi.fn();
      }
    }
    window.SpeechRecognition = MockSpeechRecognition;
    const speakMock = vi.fn();
    window.speechSynthesis = {
      speak: speakMock,
      cancel: vi.fn(),
      getVoices: () => [{ lang: 'hi-IN', name: 'Hindi India' }],
    };
    class MockUtterance {
      constructor(text) {
        this.text = text;
      }
    }
    window.SpeechSynthesisUtterance = MockUtterance;

    render(<FarmerQueries />);

    const micBtn = await screen.findByRole('button', { name: /सक्रिय भाषा में बोलें/i });
    fireEvent.click(micBtn);
    expect(recInstance.lang).toBe('hi-IN');

    await act(async () => {
      recInstance.onresult({
        results: [[{ transcript: 'टमाटर की पत्ती पर धब्बे' }]],
      });
      recInstance.onend();
    });

    expect(screen.getByLabelText(/नया प्रश्न पूछें/i).value).toBe('टमाटर की पत्ती पर धब्बे');

    const readBtn = await screen.findByRole('button', { name: /सुनें/i });
    fireEvent.click(readBtn);
    expect(speakMock).toHaveBeenCalledTimes(1);
  });
});
