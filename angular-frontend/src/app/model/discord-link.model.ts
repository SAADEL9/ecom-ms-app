export interface DiscordLinkCode {
  code: string;
  expiresAt: string;
}

export interface DiscordLinkStatus {
  linked: boolean;
  discordUserId: string | null;
}
