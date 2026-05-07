import request from './request'

export const getUsers = (params) => request.get('/users', { params })
export const getUserOptions = () => request.get('/users/options')
export const addUser = (data) => request.post('/users', data)
export const updateUser = (id, data) => request.put(`/users/${id}`, data)
export const deleteUser = (id) => request.delete(`/users/${id}`)
