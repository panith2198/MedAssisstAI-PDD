import { useEffect } from 'react';
import { useMutation, useQuery } from '@tanstack/react-query';
import { chatApi } from '../api/chatApi';
import { useChatStore } from '../store/chatStore';
import { queryClient } from '../config/queryClient';
import { streamSSE } from '../lib/sse';
import { API_BASE_URL } from '../config/constants';

export const useChat = () => {
  const {
    messages,
    setMessages,
    addMessage,
    updateLastMessageContent,
    updateLastMessageSources,
    setIsStreaming,
    setStreamingContent,
    setActiveSources,
    currentConversationId,
    setCurrentConversationId,
    setConversations,
  } = useChatStore();

  const useConversations = () => {
    return useQuery({
      queryKey: ['conversations'],
      queryFn: async () => {
        const data = await chatApi.getConversations();
        const convList = data.conversations || [];
        setConversations(convList);
        return convList;
      },
    });
  };

  const useMessages = (convId) => {
    const query = useQuery({
      queryKey: ['messages', convId],
      queryFn: async () => {
        if (!convId) return [];
        const data = await chatApi.getMessages(convId);
        return data.messages || [];
      },
      enabled: !!convId,
    });

    const fetchedMessages = query.data;
    useEffect(() => {
      if (fetchedMessages) {
        setMessages(fetchedMessages);
      }
    }, [fetchedMessages, setMessages]);

    return query;
  };

  const createConversation = useMutation({
    mutationFn: chatApi.createConversation,
    onSuccess: (data) => {
      setCurrentConversationId(data.conversation_id);
      queryClient.invalidateQueries({ queryKey: ['conversations'] });
    },
  });

  const deleteConversation = useMutation({
    mutationFn: chatApi.deleteConversation,
    onSuccess: () => {
      setCurrentConversationId(null);
      setMessages([]);
      queryClient.invalidateQueries({ queryKey: ['conversations'] });
    },
  });

  const clearMessages = useMutation({
    mutationFn: chatApi.clearMessages,
    onSuccess: () => {
      setMessages([]);
    },
  });

  // Fetch-based SSE Chat Stream Response
  const sendStreamingMessage = async (content, language = 'en') => {
    if (!currentConversationId) return;

    // 1. Add user message locally
    const userMsg = {
      message_id: `user-${Date.now()}`,
      role: 'user',
      content,
      language,
      created_at: new Date().toISOString(),
    };
    addMessage(userMsg);

    // 2. Add empty assistant message placeholder to stream into
    const assistantMsgId = `assistant-${Date.now()}`;
    const assistantMsg = {
      message_id: assistantMsgId,
      role: 'assistant',
      content: '',
      language,
      created_at: new Date().toISOString(),
    };
    addMessage(assistantMsg);

    setIsStreaming(true);
    setStreamingContent('');
    setActiveSources([]);

    let accumulatedContent = '';

    await streamSSE({
      url: `${API_BASE_URL}/chat/conversations/${currentConversationId}/messages`,
      method: 'POST',
      body: { content, language },
      onMessage: (parsed) => {
        if (parsed.reply) {
          accumulatedContent += parsed.reply;
          setStreamingContent(accumulatedContent);
          updateLastMessageContent(accumulatedContent);
        }
        if (parsed.content) {
          accumulatedContent += parsed.content;
          setStreamingContent(accumulatedContent);
          updateLastMessageContent(accumulatedContent);
        }
        if (parsed.sources && parsed.sources.length > 0) {
          setActiveSources(parsed.sources);
          updateLastMessageSources(parsed.sources);
        }
      },
      onError: (error) => {
        accumulatedContent += `\n\n*[Error: Failed to stream response]*`;
        setStreamingContent(accumulatedContent);
        updateLastMessageContent(accumulatedContent);
        setIsStreaming(false);
      },
      onComplete: () => {
        setIsStreaming(false);
        queryClient.invalidateQueries({ queryKey: ['messages', currentConversationId] });
      },
    });
  };

  return {
    useConversations,
    useMessages,
    createConversation: createConversation.mutateAsync,
    isCreatingConversation: createConversation.isPending,
    deleteConversation: deleteConversation.mutateAsync,
    isDeletingConversation: deleteConversation.isPending,
    clearMessages: clearMessages.mutateAsync,
    sendStreamingMessage,
    messages,
    currentConversationId,
    setCurrentConversationId,
  };
};
