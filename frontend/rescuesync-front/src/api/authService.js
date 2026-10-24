import api from './api.js'

export async function login(username, password) {
	const response = await api.post(
		'/auth/login',
		{ username, password },
		{ skipAuth: true }
	)

	return response.data
}
