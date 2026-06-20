import * as React from "react";
import { Github, Menu, Settings } from "lucide-react";

import { Button } from "@/components/ui/button";
import { useAuthStore } from "@/stores/authStore";
import { useChatStore } from "@/stores/chatStore";

const GITHUB_REPO_URL = "https://github.com/panchenduo/cs599-project/";

interface HeaderProps {
  onToggleSidebar: () => void;
}

export function Header({ onToggleSidebar }: HeaderProps) {
  const { currentSessionId, sessions } = useChatStore();
  const { user } = useAuthStore();
  const currentSession = React.useMemo(
    () => sessions.find((session) => session.id === currentSessionId),
    [sessions, currentSessionId]
  );

  return (
    <header className="sticky top-0 z-20 bg-white">
      <div className="flex h-16 items-center justify-between px-6">
        <div className="flex items-center gap-2">
          <Button
            variant="ghost"
            size="icon"
            onClick={onToggleSidebar}
            aria-label="切换侧边栏"
            className="text-gray-500 hover:bg-gray-100 lg:hidden"
          >
            <Menu className="h-5 w-5" />
          </Button>
          <p className="text-base font-medium text-gray-900">
            {currentSession?.title || "新对话"}
          </p>
        </div>
        <div className="flex items-center gap-2">
          <a
            href={GITHUB_REPO_URL}
            target="_blank"
            rel="noreferrer"
            className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-gray-200 text-gray-600 transition hover:bg-gray-100 hover:text-gray-900"
            aria-label="打开 GitHub 仓库"
            title="GitHub"
          >
            <Github className="h-4 w-4" />
          </a>
          {user?.role === "admin" ? (
            <Button
              variant="outline"
              className="hidden items-center gap-2 sm:inline-flex"
              onClick={() => window.open("/admin", "_blank")}
            >
              <Settings className="h-4 w-4" />
              管理后台
            </Button>
          ) : null}
        </div>
      </div>
    </header>
  );
}
