import React, { useState, useEffect, useRef } from 'react';
import ChatBubble from '../../components/shared/ChatBubble';
import MedDisclaimer from '../../components/shared/MedDisclaimer';
import { useChat } from '../../hooks/useChat';
import { useChatStore } from '../../store/chatStore';
import { Card } from '../../components/ui/card';
import { Button } from '../../components/ui/button';
import { Input } from '../../components/ui/input';
import { 
  Send, Plus, Trash2, MessageSquare, 
  FileSpreadsheet, ShieldAlert, Loader2,
  Stethoscope, ArrowUpRight, Sparkles, Clock, Hash, PanelLeftClose, PanelLeft
} from 'lucide-react';
import ConfirmDialog from '../../components/shared/ConfirmDialog';
import { useNavigate } from 'react-router-dom';

// ─── Relative Time Formatter ────────────────────────────────────────────────────

const relativeTime = (dateStr) => {
  if (!dateStr) return '';
  const now = new Date();
  const date = new Date(dateStr);
  const diffMs = now - date;
  const diffMin = Math.floor(diffMs / 60000);
  const diffHr = Math.floor(diffMs / 3600000);
  const diffDay = Math.floor(diffMs / 86400000);

  if (diffMin < 1) return 'Just now';
  if (diffMin < 60) return `${diffMin}m ago`;
  if (diffHr < 24) return `${diffHr}h ago`;
  if (diffDay < 7) return `${diffDay}d ago`;
  return date.toLocaleDateString(undefined, { month: 'short', day: 'numeric' });
};

// ─── ChatPage Component ─────────────────────────────────────────────────────────

export default function ChatPage() {
  const {
    useMessages,
    useConversations,
    createConversation,
    deleteConversation,
    isDeletingConversation,
    sendStreamingMessage,
    currentConversationId,
    setCurrentConversationId,
  } = useChat();

  const { messages, isStreaming, activeSources, conversations, setConversations } = useChatStore();
  const navigate = useNavigate();

  const [inputText, setInputText] = useState('');
  const [conversationToDelete, setConversationToDelete] = useState(null);
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const messagesEndRef = useRef(null);
  const inputRef = useRef(null);

  // Queries
  const { isLoading: isLoadingConversations } = useConversations();
  const { isLoading: isLoadingMessages } = useMessages(currentConversationId);

  // Auto scroll
  const scrollToBottom = () => messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  useEffect(() => { scrollToBottom(); }, [messages, isStreaming]);
  useEffect(() => { inputRef.current?.focus(); }, [currentConversationId]);

  const handleSend = async (e) => {
    e.preventDefault();
    if (!inputText.trim() || isStreaming) return;
    const text = inputText;
    setInputText('');
    await sendStreamingMessage(text, 'en');
  };

  const handleCreateNewGeneralChat = async () => {
    try {
      const res = await createConversation({
        context_type: 'general',
        title: `General Consultation: ${new Date().toLocaleDateString()}`,
      });
      const newConv = {
        conversation_id: res.conversation_id,
        context_type: 'general',
        title: `General Consultation: ${new Date().toLocaleDateString()}`,
        message_count: 0,
        created_at: new Date().toISOString()
      };
      setConversations([newConv, ...conversations]);
    } catch (err) {}
  };

  const handleDeleteChat = async () => {
    if (!conversationToDelete) return;
    try {
      await deleteConversation(conversationToDelete);
      setConversations(conversations.filter(c => c.conversation_id !== conversationToDelete));
      setConversationToDelete(null);
    } catch (e) {}
  };


  const getContextConfig = (type) => {
    switch (type) {
      case 'symptom': return {
        icon: <ShieldAlert className="w-3.5 h-3.5" />,
        color: 'text-orange-500 dark:text-orange-400',
        bg: 'bg-orange-500/10 dark:bg-orange-500/10',
        border: 'border-orange-500/15 dark:border-orange-500/20',
        label: 'Symptom Analysis'
      };
      case 'lab': return {
        icon: <FileSpreadsheet className="w-3.5 h-3.5" />,
        color: 'text-sky-500 dark:text-sky-400',
        bg: 'bg-sky-500/10 dark:bg-sky-500/10',
        border: 'border-sky-500/15 dark:border-sky-500/20',
        label: 'Lab Report'
      };
      case 'general':
      default: return {
        icon: <MessageSquare className="w-3.5 h-3.5" />,
        color: 'text-teal-500 dark:text-teal-400',
        bg: 'bg-teal-500/10 dark:bg-teal-500/10',
        border: 'border-teal-500/15 dark:border-teal-500/20',
        label: 'General'
      };
    }
  };

  const activeConversation = conversations.find(c => c.conversation_id === currentConversationId);
  const activeConfig = activeConversation ? getContextConfig(activeConversation.context_type) : null;

  return (
    <div className="h-[calc(100vh-8.5rem)] flex select-none animate-in fade-in duration-300">

      {/* ── Sidebar ── */}
      <div className={`${sidebarOpen ? 'w-72' : 'w-0'} shrink-0 hidden md:flex flex-col transition-all duration-300 overflow-hidden h-full`}>
        <div className={`w-72 h-full flex flex-col bg-zinc-50/80 dark:bg-zinc-950/50 border-r border-zinc-200/60 dark:border-zinc-800/60`}>
          {/* Sidebar Header */}
          <div className="p-3 border-b border-zinc-200/50 dark:border-zinc-800/50">
            <Button
              onClick={handleCreateNewGeneralChat}
              className="w-full h-9 text-xs font-bold gap-1.5 bg-gradient-to-r from-teal-600 to-teal-700 hover:from-teal-700 hover:to-teal-800 text-white dark:from-teal-500 dark:to-teal-600 dark:hover:from-teal-400 dark:hover:to-teal-500 dark:text-zinc-950 transition-all shadow-sm cursor-pointer rounded-xl"
            >
              <Plus className="w-3.5 h-3.5" /> New Consultation
            </Button>
          </div>

          {/* Conversation List */}
          <div className="flex-1 overflow-y-auto p-2 space-y-0.5">
            {isLoadingConversations ? (
              <div className="flex flex-col items-center justify-center py-16 text-zinc-400 gap-2">
                <Loader2 className="w-5 h-5 animate-spin text-teal-500" />
                <span className="text-[10px] font-bold uppercase tracking-wider">Loading...</span>
              </div>
            ) : conversations.length === 0 ? (
              <div className="text-center py-16 px-4 text-zinc-400 dark:text-zinc-500">
                <MessageSquare className="w-8 h-8 mx-auto mb-3 text-zinc-300 dark:text-zinc-600" />
                <p className="text-[11px] font-semibold">No conversations yet</p>
                <p className="text-[10px] mt-1 text-zinc-400">Start a new consultation above</p>
              </div>
            ) : (
              conversations.map((conv) => {
                const cfg = getContextConfig(conv.context_type);
                const isActive = currentConversationId === conv.conversation_id;

                return (
                  <div
                    key={conv.conversation_id}
                    onClick={() => setCurrentConversationId(conv.conversation_id)}
                    className={`group flex items-start gap-2.5 p-2.5 rounded-xl cursor-pointer transition-all duration-200 ${
                      isActive
                        ? 'bg-white dark:bg-zinc-900/70 shadow-sm border border-zinc-200/80 dark:border-zinc-700/60'
                        : 'hover:bg-white/60 dark:hover:bg-zinc-900/30 border border-transparent'
                    }`}
                  >
                    {/* Context Icon */}
                    <div className={`shrink-0 w-7 h-7 rounded-lg flex items-center justify-center ${cfg.bg} ${cfg.border} border ${cfg.color} mt-0.5`}>
                      {cfg.icon}
                    </div>

                    {/* Content */}
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center justify-between gap-1">
                        <span className={`text-[11px] font-bold truncate block ${isActive ? 'text-zinc-900 dark:text-zinc-100' : 'text-zinc-600 dark:text-zinc-400'}`}>
                          {conv.title || 'General Chat'}
                        </span>
                        <button
                          onClick={(e) => {
                            e.stopPropagation();
                            setConversationToDelete(conv.conversation_id);
                          }}
                          className="text-zinc-450 hover:text-red-500 transition-colors p-0.5 rounded opacity-0 group-hover:opacity-100 cursor-pointer shrink-0"
                          title="Delete conversation"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>

                      <div className="flex items-center gap-2 mt-0.5">
                        <span className={`text-[9px] font-bold uppercase tracking-wider ${cfg.color}`}>{cfg.label}</span>
                        <span className="text-[9px] text-zinc-400 dark:text-zinc-500 flex items-center gap-0.5">
                          <Clock className="w-2.5 h-2.5" />
                          {relativeTime(conv.created_at)}
                        </span>
                        {conv.message_count > 0 && (
                          <span className="text-[9px] text-zinc-400 dark:text-zinc-500 flex items-center gap-0.5">
                            <Hash className="w-2.5 h-2.5" />
                            {conv.message_count}
                          </span>
                        )}
                      </div>

                      {/* Lab report "View Report" link */}
                      {conv.context_type === 'lab' && conv.reference_id && (
                        <button
                          onClick={(e) => {
                            e.stopPropagation();
                            navigate(`/dashboard/lab-reports/${conv.reference_id}`);
                          }}
                          className="mt-1 inline-flex items-center gap-0.5 text-[9px] font-bold text-sky-500 hover:text-sky-600 dark:text-sky-400 dark:hover:text-sky-300 transition-colors cursor-pointer"
                        >
                          <ArrowUpRight className="w-2.5 h-2.5" /> View Lab Report
                        </button>
                      )}
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </div>
      </div>

      {/* ── Main Chat Area ── */}
      <div className="flex-1 flex flex-col h-full min-w-0">
        {currentConversationId ? (
          <>
            {/* Chat Header */}
            <div className="h-14 border-b border-zinc-200/50 dark:border-zinc-800/50 bg-white/80 dark:bg-zinc-950/40 backdrop-blur-sm flex items-center justify-between px-4 shrink-0">
              <div className="flex items-center gap-3 min-w-0">
                {/* Sidebar toggle */}
                <button
                  onClick={() => setSidebarOpen(!sidebarOpen)}
                  className="hidden md:flex w-7 h-7 items-center justify-center rounded-lg hover:bg-zinc-100 dark:hover:bg-zinc-800 text-zinc-400 transition-colors cursor-pointer"
                >
                  {sidebarOpen ? <PanelLeftClose className="w-4 h-4" /> : <PanelLeft className="w-4 h-4" />}
                </button>

                {/* Avatar */}
                <div className="w-8 h-8 rounded-full bg-gradient-to-br from-teal-500 to-teal-700 flex items-center justify-center text-white shadow-sm shrink-0">
                  <Stethoscope className="w-4 h-4" />
                </div>

                {/* Title and context */}
                <div className="min-w-0">
                  <h2 className="text-xs font-bold text-zinc-800 dark:text-zinc-200 truncate">
                    {activeConversation?.title || 'Clinical Assistant'}
                  </h2>
                  <div className="flex items-center gap-2">
                    {activeConfig && (
                      <span className={`text-[9px] font-bold uppercase tracking-wider ${activeConfig.color}`}>
                        {activeConfig.label}
                      </span>
                    )}
                    {activeConversation?.context_type === 'lab' && activeConversation?.reference_id && (
                      <button
                        onClick={() => navigate(`/dashboard/lab-reports/${activeConversation.reference_id}`)}
                        className="inline-flex items-center gap-0.5 text-[9px] font-bold text-sky-500 hover:text-sky-600 dark:text-sky-400 dark:hover:text-sky-300 transition-colors cursor-pointer"
                      >
                        <ArrowUpRight className="w-2.5 h-2.5" /> View Report
                      </button>
                    )}
                  </div>
                </div>
              </div>

              {/* Actions */}
              <Button
                onClick={() => setConversationToDelete(currentConversationId)}
                variant="ghost"
                size="icon"
                className="text-zinc-400 hover:text-red-500 hover:bg-red-50 dark:hover:bg-red-950/20 transition-colors cursor-pointer"
              >
                <Trash2 className="w-4 h-4" />
              </Button>
            </div>

            {/* Chat Messages */}
            <div className="flex-1 overflow-y-auto px-4 md:px-6 lg:px-8 py-4">
              <div className="max-w-3xl mx-auto space-y-1">
                <MedDisclaimer />

                {isLoadingMessages ? (
                  <div className="flex flex-col items-center justify-center py-20 text-zinc-400 gap-2">
                    <Loader2 className="w-6 h-6 animate-spin text-teal-500" />
                    <span className="text-[10px] font-bold uppercase tracking-wider">Loading messages...</span>
                  </div>
                ) : (
                  messages.map((msg, idx) => (
                    <ChatBubble
                      key={msg.message_id}
                      message={msg}
                      sources={(msg.role === 'assistant' && idx === messages.length - 1 && isStreaming) ? activeSources : []}
                      isStreaming={isStreaming && idx === messages.length - 1}
                    />
                  ))
                )}
                <div ref={messagesEndRef} />
              </div>
            </div>

            {/* Input Form */}
            <div className="border-t border-zinc-200/50 dark:border-zinc-800/50 bg-white/60 dark:bg-zinc-950/30 backdrop-blur-sm p-3 md:p-4 shrink-0">
              <form onSubmit={handleSend} className="max-w-3xl mx-auto flex gap-2 items-center">
                <div className="flex-1 relative">
                  <Input
                    ref={inputRef}
                    placeholder="Ask a clinical question..."
                    value={inputText}
                    onChange={(e) => setInputText(e.target.value)}
                    className="h-11 text-sm pl-4 pr-4 bg-white dark:bg-zinc-900 border-zinc-200 dark:border-zinc-800 focus-visible:ring-teal-500/30 focus-visible:border-teal-500 rounded-xl shadow-sm"
                    disabled={isStreaming}
                    required
                  />
                </div>
                <Button
                  type="submit"
                  size="icon"
                  className="h-11 w-11 bg-gradient-to-r from-teal-600 to-teal-700 hover:from-teal-700 hover:to-teal-800 text-white dark:from-teal-500 dark:to-teal-600 dark:hover:from-teal-400 dark:hover:to-teal-500 dark:text-zinc-950 shrink-0 transition-all cursor-pointer rounded-xl shadow-sm"
                  disabled={isStreaming}
                >
                  {isStreaming ? <Loader2 className="w-4 h-4 animate-spin" /> : <Send className="w-4 h-4" />}
                </Button>
              </form>
              <p className="text-center text-[9px] text-zinc-400 dark:text-zinc-500 mt-2 font-medium select-none">
                MedAssist AI • Powered by Mistral LLM &mdash; Not a substitute for professional medical advice
              </p>
            </div>
          </>
        ) : (
          /* ── Empty State ── */
          <div className="flex-1 flex flex-col items-center justify-center p-6 text-center animate-in fade-in duration-500">
            {/* Sidebar toggle when no chat active */}
            <div className="absolute top-4 left-4">
              <button
                onClick={() => setSidebarOpen(!sidebarOpen)}
                className="hidden md:flex w-7 h-7 items-center justify-center rounded-lg hover:bg-zinc-100 dark:hover:bg-zinc-800 text-zinc-400 transition-colors cursor-pointer"
              >
                {sidebarOpen ? <PanelLeftClose className="w-4 h-4" /> : <PanelLeft className="w-4 h-4" />}
              </button>
            </div>

            {/* Hero Icon */}
            <div className="w-20 h-20 rounded-3xl bg-gradient-to-br from-teal-500/20 to-teal-600/10 dark:from-teal-500/10 dark:to-teal-600/5 flex items-center justify-center mb-5 shadow-inner">
              <Sparkles className="w-10 h-10 text-teal-500 dark:text-teal-400" />
            </div>

            <h3 className="text-lg font-bold text-zinc-800 dark:text-zinc-200">Clinical AI Assistant</h3>
            <p className="text-sm text-zinc-500 dark:text-zinc-400 max-w-sm mt-2 leading-relaxed">
              Get instant medical guidance powered by advanced AI. Start a new consultation or select an existing one from the sidebar.
            </p>

            {/* Feature Cards */}
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 mt-8 max-w-lg w-full">
              {[
                { icon: <MessageSquare className="w-5 h-5" />, title: 'General Queries', desc: 'Ask any medical question', color: 'text-teal-500' },
                { icon: <FileSpreadsheet className="w-5 h-5" />, title: 'Lab Follow-up', desc: 'Discuss lab report results', color: 'text-sky-500' },
                { icon: <ShieldAlert className="w-5 h-5" />, title: 'Symptom Analysis', desc: 'Deep-dive into symptoms', color: 'text-orange-500' },
              ].map((feat, idx) => (
                <div key={idx} className="p-4 rounded-2xl border border-zinc-200/60 dark:border-zinc-800/50 bg-white/50 dark:bg-zinc-900/30 text-center space-y-1.5">
                  <div className={`${feat.color} mx-auto`}>{feat.icon}</div>
                  <p className="text-xs font-bold text-zinc-700 dark:text-zinc-300">{feat.title}</p>
                  <p className="text-[10px] text-zinc-400">{feat.desc}</p>
                </div>
              ))}
            </div>

            <Button
              onClick={handleCreateNewGeneralChat}
              className="mt-8 bg-gradient-to-r from-teal-600 to-teal-700 hover:from-teal-700 hover:to-teal-800 text-white dark:from-teal-500 dark:to-teal-600 dark:hover:from-teal-400 dark:hover:to-teal-500 dark:text-zinc-950 text-sm font-bold gap-2 cursor-pointer shadow-md transition-all rounded-xl px-6 h-11"
            >
              <Plus className="w-4 h-4" /> Start New Consultation
            </Button>
          </div>
        )}
      </div>

      {/* Confirm Deletion Dialog */}
      <ConfirmDialog
        open={conversationToDelete !== null}
        onOpenChange={(open) => !open && setConversationToDelete(null)}
        title="Delete Conversation"
        description="This will permanently delete this conversation history and all referenced messages. This action cannot be undone."
        onConfirm={handleDeleteChat}
        isPending={isDeletingConversation}
      />
    </div>
  );
}
