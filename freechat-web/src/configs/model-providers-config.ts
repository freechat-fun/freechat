const providers = [
  {
    label: 'OpenAI',
    provider: 'open_ai',
    enableApiKey: true,
  },
  {
    label: 'Google AI',
    provider: 'google_ai',
    enableApiKey: true,
  },
  {
    label: 'DashScope',
    provider: 'dash_scope',
    enableApiKey: true,
  },
  {
    label: 'Ollama',
    provider: 'ollama',
    enableApiKey: false,
  },
];

const defaultModels = {
  open_ai: '[open_ai]gpt-4o-mini',
  google_ai: '[google_ai]gemini-2.5-flash',
  dash_scope: '[dash_scope]qwen-max',
  ollama: '[ollama]deepseek-r1:8b|text2chat',
};

const defaultBaseURLs = {
  open_ai: 'https://api.openai.com/v1',
  google_ai: 'https://generativelanguage.googleapis.com/v1beta',
  dash_scope: 'https://dashscope.aliyuncs.com/api/v1',
  ollama: 'https://localhost:11434',
};

const defaultImageModels = {
  dash_scope: '[dash_scope]qwen-image-3.5|multimodal',
  open_ai: '[open_ai]gpt-image-2.6-flare|text2image',
  google_ai: '[google_ai]gemini-nano-banana-3|text2image',
};

const imageModelPresets = [
  {
    modelId: '[dash_scope]qwen-image-3.5|multimodal',
    provider: 'dash_scope',
    name: 'qwen-image-3.5',
    type: 'multimodal',
  },
  {
    modelId: '[dash_scope]qwen-image-3.0|multimodal',
    provider: 'dash_scope',
    name: 'qwen-image-3.0',
    type: 'multimodal',
  },
  {
    modelId: '[dash_scope]qwen-image-3.0-pro|multimodal',
    provider: 'dash_scope',
    name: 'qwen-image-3.0-pro',
    type: 'multimodal',
  },
  {
    modelId: '[dash_scope]qwen-image-2.1-pro|multimodal',
    provider: 'dash_scope',
    name: 'qwen-image-2.1-pro',
    type: 'multimodal',
  },
  {
    modelId: '[dash_scope]qwen-image-2.1-turbo|multimodal',
    provider: 'dash_scope',
    name: 'qwen-image-2.1-turbo',
    type: 'multimodal',
  },
  {
    modelId: '[open_ai]gpt-image-2.6-sunburst|text2image',
    provider: 'open_ai',
    name: 'gpt-image-2.6-sunburst',
    type: 'text2image',
  },
  {
    modelId: '[open_ai]gpt-image-2.6-flare|text2image',
    provider: 'open_ai',
    name: 'gpt-image-2.6-flare',
    type: 'text2image',
  },
  {
    modelId: '[open_ai]gpt-image-2.5-sunburst|text2image',
    provider: 'open_ai',
    name: 'gpt-image-2.5-sunburst',
    type: 'text2image',
  },
  {
    modelId: '[open_ai]gpt-image-2.5-flare|text2image',
    provider: 'open_ai',
    name: 'gpt-image-2.5-flare',
    type: 'text2image',
  },
  {
    modelId: '[google_ai]gemini-nano-banana-3|text2image',
    provider: 'google_ai',
    name: 'gemini-nano-banana-3',
    type: 'text2image',
  },
  {
    modelId: '[google_ai]gemini-3-pro-image|text2image',
    provider: 'google_ai',
    name: 'gemini-3-pro-image',
    type: 'text2image',
  },
  {
    modelId: '[google_ai]gemini-3.1-flash-image|text2image',
    provider: 'google_ai',
    name: 'gemini-3.1-flash-image',
    type: 'text2image',
  },
  {
    modelId: '[google_ai]gemini-3.1-flash-lite-image|text2image',
    provider: 'google_ai',
    name: 'gemini-3.1-flash-lite-image',
    type: 'text2image',
  },
];

const defaultEmotionModels = {
  dash_scope: '[dash_scope]decision-model|decision',
  open_ai: '[open_ai]gpt-6-luna|decision',
  google_ai: '[google_ai]gemini-decision-2|decision',
};

const defaultEmotionBaseURLs = {
  dash_scope: 'https://dashscope.aliyuncs.com/compatible-mode/v1',
  open_ai: 'https://api.openai.com/v1',
  google_ai: 'https://generativelanguage.googleapis.com/v1beta',
};

const emotionModelPresets = [
  {
    modelId: '[dash_scope]decision-model|decision',
    provider: 'dash_scope',
    name: 'decision-model',
    type: 'decision',
  },
  {
    modelId: '[open_ai]gpt-6-luna|decision',
    provider: 'open_ai',
    name: 'gpt-6-luna',
    type: 'decision',
  },
  {
    modelId: '[google_ai]gemini-decision-2|decision',
    provider: 'google_ai',
    name: 'gemini-decision-2',
    type: 'decision',
  },
  {
    modelId: '[google_ai]gemini-decision-1|decision',
    provider: 'google_ai',
    name: 'gemini-decision-1',
    type: 'decision',
  },
];

export {
  providers,
  defaultModels,
  defaultBaseURLs,
  defaultImageModels,
  imageModelPresets,
  defaultEmotionModels,
  defaultEmotionBaseURLs,
  emotionModelPresets,
};
