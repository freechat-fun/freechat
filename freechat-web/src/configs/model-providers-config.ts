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
  dash_scope: '[dash_scope]qwen-image-2.0|multimodal',
};

export { providers, defaultModels, defaultBaseURLs, defaultImageModels };
