import React, { useEffect, useRef, useState } from 'react';
import { Bot, Send, Trash2, AlertTriangle, Languages } from 'lucide-react';
import DashboardLayout from '../layouts/DashboardLayout';
import { chatApi, healthApi } from '../services/api';
import { getFriendlyErrorMessage } from '../utils/errorUtils';

const SUGGESTIONS_EN = [
  'What does my hemoglobin result mean?',
  'Explain my CBC report in simple language.',
  'Which values are outside the given reference range?',
  'Can you summarize all my uploaded reports?',
  'What questions should I ask Dr. Alisha?',
];

const SUGGESTIONS_MR = [
  'माझ्या हिमोग्लोबिन रिपोर्टचा अर्थ सोप्या भाषेत सांगा.',
  'कोणती मूल्ये सामान्य मर्यादेपेक्षा कमी किंवा जास्त आहेत?',
  'डॉ. अलिशा यांना कोणते प्रश्न विचारावेत?',
];

export default function ChatbotPage() {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [language, setLanguage] = useState('English');
  const [sending, setSending] = useState(false);
  const [geminiConfigured, setGeminiConfigured] = useState(true);
  const [error, setError] = useState('');
  const bottomRef = useRef(null);

  const loadHistory = async () => {
    try {
      const [h, hist] = await Promise.all([healthApi.check(), chatApi.history('default')]);
      setGeminiConfigured(Boolean(h?.geminiConfigured));
      setMessages(hist);
    } catch (err) {
      setError(getFriendlyErrorMessage(err, 'Unable to load chat history right now.'));
    }
  };

  useEffect(() => {
    loadHistory();
  }, []);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, sending]);

  const sendMessage = async (textOverride = null) => {
    const text = (textOverride ?? input).trim();
    if (!text || sending) return;

    setError('');
    if (!textOverride) setInput('');

    const optimisticUser = {
      id: `temp-${Date.now()}`,
      sender: 'USER',
      language,
      messageText: text,
      createdAt: new Date().toISOString(),
    };
    setMessages((prev) => [...prev, optimisticUser]);
    setSending(true);

    try {
      const reply = await chatApi.send(text, language, 'default');
      setMessages((prev) => [...prev, reply]);
    } catch (err) {
      setMessages((prev) => prev.filter((m) => m.id !== optimisticUser.id));
      if (!textOverride) setInput(text);
      setError(
        getFriendlyErrorMessage(
          err,
          'Arogya AI Assistant is temporarily unavailable right now. Please try again in a few moments.'
        )
      );
    } finally {
      setSending(false);
    }
  };

  const handleClear = async () => {
    try {
      await chatApi.clear('default');
      setMessages([]);
    } catch (err) {
      setError('Failed to clear conversation.');
    }
  };

  const suggestions = language === 'Marathi' ? SUGGESTIONS_MR : SUGGESTIONS_EN;

  return (
    <DashboardLayout title="Arogya AI Assistant">
      {!geminiConfigured && (
        <div className="alert alert-cream">
          <AlertTriangle size={20} style={{ flexShrink: 0, marginTop: 2 }} />
          <div>
            <strong>Gemini API Key Required:</strong> Arogya AI Assistant uses Google Gemini via the backend.
            Please configure <code>GEMINI_API_KEY</code> on the backend server to chat with your reports.
          </div>
        </div>
      )}

      {error && <div className="alert alert-cream">{error}</div>}

      <div className="card chat-container">
        <div className="card-header" style={{ marginBottom: 12 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <div className="stat-icon" style={{ width: 40, height: 40 }}>
              <Bot size={20} />
            </div>
            <div>
              <h2 className="card-title">Arogya AI Assistant</h2>
              <span style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                Answers using your own uploaded medical reports & health trends • Educational guidance only
              </span>
            </div>
          </div>

          <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <Languages size={16} color="#774D78" />
              <select
                className="form-control"
                style={{ width: 'auto', padding: '6px 12px' }}
                value={language}
                onChange={(e) => setLanguage(e.target.value)}
              >
                <option value="English">English</option>
                <option value="Marathi">मराठी (Marathi)</option>
              </select>
            </div>
            <button className="btn btn-cream btn-sm" onClick={handleClear}>
              <Trash2 size={14} /> Clear Chat
            </button>
          </div>
        </div>

        {/* Suggested Questions */}
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 12 }}>
          {suggestions.map((q) => (
            <button key={q} className="suggestion-chip" onClick={() => sendMessage(q)} disabled={sending}>
              {q}
            </button>
          ))}
        </div>

        {/* Messages */}
        <div className="chat-messages">
          {messages.length === 0 ? (
            <div className="empty-state" style={{ margin: 'auto' }}>
              <Bot size={36} color="#774D78" style={{ marginBottom: 10 }} />
              <h3 style={{ color: 'var(--primary-purple)', marginBottom: 6 }}>
                Namaste! I am Arogya AI Assistant.
              </h3>
              <p style={{ maxWidth: 480, margin: '0 auto', fontSize: '0.9rem' }}>
                Ask me about your uploaded blood or urine test values, medical terminology, or questions to discuss with Dr. Alisha.
                You can switch between English and Marathi anytime.
              </p>
            </div>
          ) : (
            messages.map((m) => (
              <div key={m.id} className={`chat-bubble ${m.sender === 'USER' ? 'user' : 'assistant'}`}>
                <div style={{ fontSize: '0.73rem', opacity: 0.78, marginBottom: 4, fontWeight: 700 }}>
                  {m.sender === 'USER' ? 'You' : 'Arogya AI Assistant'} • {m.language}
                </div>
                {m.messageText}
              </div>
            ))
          )}

          {sending && (
            <div className="chat-bubble assistant">
              <span className="spinner" /> Reviewing your reports and preparing a response...
            </div>
          )}
          <div ref={bottomRef} />
        </div>

        {/* Input Row */}
        <form
          onSubmit={(e) => {
            e.preventDefault();
            sendMessage();
          }}
          style={{ display: 'flex', gap: 10, marginTop: 14 }}
        >
          <input
            className="form-control"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder={
              language === 'Marathi'
                ? 'तुमच्या मेडिकल रिपोर्टबद्दल प्रश्न विचारा...'
                : 'Ask about your lab results, normal/abnormal values, or terms...'
            }
          />
          <button type="submit" className="btn btn-primary" disabled={sending || !input.trim()}>
            <Send size={16} /> Send
          </button>
        </form>
      </div>
    </DashboardLayout>
  );
}
