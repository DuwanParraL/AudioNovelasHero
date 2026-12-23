import React, { createContext, useCallback, useContext, useState } from 'react';
import {
  type AuthSession,
  type Chapter,
  type CreateWorkInput,
  type LoginInput,
  type RegisterInput,
  type UpdateWorkInput,
  type UserProfile,
  type Work,
  createWorkApi,
  loginApi,
  logoutApi,
  registerApi,
  toggleFollowAuthorApi,
  updateWorkApi,
} from '../services/mockApi';

export interface ToastMessage {
  id: string;
  text: string;
  tone: 'amber' | 'neutral';
}

interface PendingPremiumTarget {
  work: Work;
  chapter: Chapter;
}

export type AuthModalTab = 'login' | 'register';

interface LibraryContextValue {
  // Autenticación y roles (en memoria)
  currentUser: UserProfile | null;
  authSession: AuthSession | null;
  isAdmin: boolean;
  login: (input: LoginInput) => Promise<UserProfile>;
  register: (input: RegisterInput) => Promise<UserProfile>;
  logout: () => Promise<void>;

  isAgeVerified: boolean;
  verifyAge: () => void;
  isPremiumMember: boolean;
  activatePremium: () => void;
  followedAuthorIds: string[];
  toggleFollowAuthor: (authorId: string, authorName: string) => Promise<void>;
  createdWorksCount: number;
  catalogVersion: number;
  publishWork: (input: CreateWorkInput) => Promise<Work>;
  saveEditedWork: (input: UpdateWorkInput) => Promise<Work>;

  // Control de modales globales
  authModalOpen: boolean;
  authModalTab: AuthModalTab;
  openAuthModal: (tab?: AuthModalTab) => void;
  closeAuthModal: () => void;

  ageModalOpen: boolean;
  openAgeModal: (onVerified?: () => void) => void;
  closeAgeModal: () => void;

  premiumModalOpen: boolean;
  pendingPremiumTarget: PendingPremiumTarget | null;
  openPremiumModal: (target?: PendingPremiumTarget) => void;
  closePremiumModal: () => void;

  uploadModalOpen: boolean;
  openUploadModal: () => void;
  closeUploadModal: () => void;

  editingWork: Work | null;
  openEditModal: (work: Work) => void;
  closeEditModal: () => void;

  profileDrawerOpen: boolean;
  openProfileDrawer: () => void;
  closeProfileDrawer: () => void;

  // Toasts
  toasts: ToastMessage[];
  pushToast: (text: string, tone?: 'amber' | 'neutral') => void;
  dismissToast: (id: string) => void;
}

const LibraryContext = createContext<LibraryContextValue | undefined>(undefined);

export const LibraryProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [authSession, setAuthSession] = useState<AuthSession | null>(null);
  const currentUser = authSession?.user ?? null;
  const isAdmin = currentUser?.role === 'admin';

  const [isAgeVerified, setIsAgeVerified] = useState(false);
  const [isPremiumMember, setIsPremiumMember] = useState(false);
  const [followedAuthorIds, setFollowedAuthorIds] = useState<string[]>(['auth-valeria-montes']);
  const [createdWorksCount, setCreatedWorksCount] = useState(0);
  const [catalogVersion, setCatalogVersion] = useState(0);

  const [authModalOpen, setAuthModalOpen] = useState(false);
  const [authModalTab, setAuthModalTab] = useState<AuthModalTab>('login');

  const [ageModalOpen, setAgeModalOpen] = useState(false);
  const [ageCallback, setAgeCallback] = useState<(() => void) | null>(null);

  const [premiumModalOpen, setPremiumModalOpen] = useState(false);
  const [pendingPremiumTarget, setPendingPremiumTarget] = useState<PendingPremiumTarget | null>(null);

  const [uploadModalOpen, setUploadModalOpen] = useState(false);
  const [editingWork, setEditingWork] = useState<Work | null>(null);
  const [profileDrawerOpen, setProfileDrawerOpen] = useState(false);

  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const dismissToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const pushToast = useCallback(
    (text: string, tone: 'amber' | 'neutral' = 'amber') => {
      const id = `toast-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`;
      setToasts((prev) => [...prev.slice(-2), { id, text, tone }]);
      window.setTimeout(() => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
      }, 3600);
    },
    []
  );

  const openAuthModal = useCallback((tab: AuthModalTab = 'login') => {
    setAuthModalTab(tab);
    setAuthModalOpen(true);
  }, []);

  const closeAuthModal = useCallback(() => {
    setAuthModalOpen(false);
  }, []);

  const login = useCallback(
    async (input: LoginInput): Promise<UserProfile> => {
      const session = await loginApi(input);
      setAuthSession(session);
      setAuthModalOpen(false);
      pushToast(
        session.user.role === 'admin'
          ? 'Sesión iniciada como Administrador.'
          : `Bienvenido, ${session.user.displayName}.`
      );
      return session.user;
    },
    [pushToast]
  );

  const register = useCallback(
    async (input: RegisterInput): Promise<UserProfile> => {
      const session = await registerApi(input);
      setAuthSession(session);
      setAuthModalOpen(false);
      pushToast(`Cuenta de usuario creada para ${session.user.displayName}.`);
      return session.user;
    },
    [pushToast]
  );

  const logout = useCallback(async () => {
    await logoutApi(authSession?.token);
    setAuthSession(null);
    setUploadModalOpen(false);
    setEditingWork(null);
    setProfileDrawerOpen(false);
    pushToast('Sesión cerrada.', 'neutral');
  }, [authSession?.token, pushToast]);

  const openAgeModal = useCallback((onVerified?: () => void) => {
    setAgeCallback(() => onVerified ?? null);
    setAgeModalOpen(true);
  }, []);

  const closeAgeModal = useCallback(() => {
    setAgeModalOpen(false);
    setAgeCallback(null);
  }, []);

  const verifyAge = useCallback(() => {
    setIsAgeVerified(true);
    setAgeModalOpen(false);
    pushToast('Edad confirmada. El contenido +18 ya está visible en tu sesión.');
    if (ageCallback) {
      ageCallback();
      setAgeCallback(null);
    }
  }, [ageCallback, pushToast]);

  const openPremiumModal = useCallback((target?: PendingPremiumTarget) => {
    setPendingPremiumTarget(target ?? null);
    setPremiumModalOpen(true);
  }, []);

  const closePremiumModal = useCallback(() => {
    setPremiumModalOpen(false);
    setPendingPremiumTarget(null);
  }, []);

  const activatePremium = useCallback(() => {
    setIsPremiumMember(true);
    setPremiumModalOpen(false);
    pushToast('Audionovelas Hero Plus activado (simulación). Todos los capítulos están desbloqueados.');
  }, [pushToast]);

  const toggleFollowAuthor = useCallback(
    async (authorId: string, authorName: string) => {
      const alreadyFollowing = followedAuthorIds.includes(authorId);
      const nextFollow = !alreadyFollowing;

      setFollowedAuthorIds((prev) =>
        nextFollow ? [...prev, authorId] : prev.filter((id) => id !== authorId)
      );

      await toggleFollowAuthorApi(authorId, nextFollow);
      setCatalogVersion((v) => v + 1);
      pushToast(
        nextFollow ? `Ahora sigues a ${authorName}.` : `Dejaste de seguir a ${authorName}.`,
        'neutral'
      );
    },
    [followedAuthorIds, pushToast]
  );

  const openUploadModal = useCallback(() => {
    if (!isAdmin) {
      pushToast('Solo el administrador puede subir nuevas obras.', 'neutral');
      openAuthModal('login');
      return;
    }
    setEditingWork(null);
    setUploadModalOpen(true);
  }, [isAdmin, openAuthModal, pushToast]);

  const openEditModal = useCallback(
    (work: Work) => {
      if (!isAdmin) {
        pushToast('Solo el administrador puede editar obras subidas.', 'neutral');
        openAuthModal('login');
        return;
      }
      setEditingWork(work);
      setUploadModalOpen(true);
    },
    [isAdmin, openAuthModal, pushToast]
  );

  const closeUploadModal = useCallback(() => {
    setUploadModalOpen(false);
    setEditingWork(null);
  }, []);

  const publishWork = useCallback(
    async (input: CreateWorkInput): Promise<Work> => {
      const created = await createWorkApi(input, authSession);
      setCreatedWorksCount((c) => c + 1);
      setCatalogVersion((v) => v + 1);
      setUploadModalOpen(false);
      setEditingWork(null);
      pushToast(`"${created.title}" se publicó en el catálogo.`);
      return created;
    },
    [authSession, pushToast]
  );

  const saveEditedWork = useCallback(
    async (input: UpdateWorkInput): Promise<Work> => {
      const updated = await updateWorkApi(input, authSession);
      setCatalogVersion((v) => v + 1);
      setUploadModalOpen(false);
      setEditingWork(null);
      pushToast(`Cambios guardados en "${updated.title}".`);
      return updated;
    },
    [authSession, pushToast]
  );

  return (
    <LibraryContext.Provider
      value={{
        currentUser,
        authSession,
        isAdmin,
        login,
        register,
        logout,
        isAgeVerified,
        verifyAge,
        isPremiumMember,
        activatePremium,
        followedAuthorIds,
        toggleFollowAuthor,
        createdWorksCount,
        catalogVersion,
        publishWork,
        saveEditedWork,
        authModalOpen,
        authModalTab,
        openAuthModal,
        closeAuthModal,
        ageModalOpen,
        openAgeModal,
        closeAgeModal,
        premiumModalOpen,
        pendingPremiumTarget,
        openPremiumModal,
        closePremiumModal,
        uploadModalOpen,
        openUploadModal,
        closeUploadModal,
        editingWork,
        openEditModal,
        closeEditModal: closeUploadModal,
        profileDrawerOpen,
        openProfileDrawer: () => setProfileDrawerOpen(true),
        closeProfileDrawer: () => setProfileDrawerOpen(false),
        toasts,
        pushToast,
        dismissToast,
      }}
    >
      {children}
    </LibraryContext.Provider>
  );
};

export function useLibrary(): LibraryContextValue {
  const ctx = useContext(LibraryContext);
  if (!ctx) throw new Error('useLibrary debe usarse dentro de LibraryProvider');
  return ctx;
}
